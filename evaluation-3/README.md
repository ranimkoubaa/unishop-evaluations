# Évaluation 3 : architecture orientée services et orchestration BPMN de UniShop

Compte rendu complet : [`compte-rendu/Compte_Rendu_Evaluation3_Orchestration_BPMN_UniShop_Ranim_Koubaa.pdf`](compte-rendu/Compte_Rendu_Evaluation3_Orchestration_BPMN_UniShop_Ranim_Koubaa.pdf)
(versions DOCX et HTML dans le même dossier).

Un orchestrateur Spring Boot embarquant **Camunda Platform 7.24.0** exécute le processus BPMN 2.0
`processus-commande-unishop`. Chaque activité de service consomme l'API REST UniShop de l'évaluation 2
(`GET /api/produits/{id}`, `POST /api/commandes`, `GET /api/commandes/{id}`). L'API de l'évaluation 2 n'a pas
été modifiée : elle joue le rôle de fournisseur de services. Le processus gère les refus métier (produit
introuvable, stock insuffisant, création refusée) et les pannes techniques (événements d'erreur bornés vers
`finServiceIndisponible`).

## Contenu

```text
evaluation-3/
├── UniShop_Orchestrateur_BPMN/                 # projet Maven de l'orchestrateur
│   ├── pom.xml
│   ├── src/main/java/tn/unishop/orchestrateur/
│   │   ├── client/                             # UniShopClient, DTO et exceptions typées
│   │   ├── config/                             # RestClientConfig, OpenApiConfig
│   │   ├── delegate/                           # 5 JavaDelegate reliés aux activités BPMN
│   │   ├── service/                            # OrchestrationService, ResultatService
│   │   └── web/                                # OrchestrationController, GlobalExceptionHandler, DTO
│   ├── src/main/resources/
│   │   ├── bpmn/processus-commande-unishop.bpmn # processus BPMN 2.0 exécutable
│   │   ├── static/console.html                 # console d'orchestration (scénarios, trace, historique)
│   │   └── application.yml                     # port 8084, H2 fichier, Camunda, UniShop, logs UTF-8
│   ├── src/test/                               # 13 tests d'intégration avec stub HTTP local
│   └── target/unishop-orchestrateur-bpmn-3.0.0.jar  # JAR exécutable construit (environ 62 Mo)
└── compte-rendu/
    ├── Compte_Rendu_Evaluation3_Orchestration_BPMN_UniShop_Ranim_Koubaa.pdf
    ├── Compte_Rendu_Evaluation3_Orchestration_BPMN_UniShop_Ranim_Koubaa.docx
    ├── compte_rendu_evaluation3_Ranim_Koubaa.html
    ├── captures/                               # 22 captures réelles (terminal, console, navigateur, Cockpit)
    └── logs/                                   # journaux orchestrateur, API UniShop et tests Maven
```

## Architecture

```text
Client HTTP (console, curl, Swagger UI)
        |
        v
OrchestrationController (/api/orchestration)
        |
        v
OrchestrationService  ->  RuntimeService (Camunda)  ->  processus-commande-unishop
                                                             |
                 +-------------------------------------------+--------------------------------------+
                 |                                           |                                      |
                 v                                           v                                      v
        VerifierProduitDelegate                    CreerCommandeDelegate                  VerifierCommandeDelegate
                 |                                           |                                      |
                 +---------------------> UniShopClient (RestClient, délais 3 s / 8 s) <-------------+
                                                             |
                                                             v
                                             API REST UniShop (évaluation 2, port 8083)
                                                             |
                                                             v
                                                   MySQL / MariaDB unishop_db
```

Principaux choix :

- **Camunda Platform 7.24.0** embarqué dans Spring Boot 3.5.6, avec l'API REST `/engine-rest` et les interfaces
  web Cockpit, Tasklist et Admin sous `/camunda`.
- **Java 17 cible**, exécuté sur JDK 21.0.11, Maven 3.9.9.
- **H2 fichier** `./data/camunda-db` pour le moteur (définitions, instances, historique complet), sans toucher à
  la base métier MariaDB.
- **Spring RestClient** avec délais explicites : 3 s pour la connexion, 8 s pour la lecture.
- **Historique complet** (`history-level: full`) et reconstruction du résultat par `ResultatService` : statut
  déduit de l'événement de fin, trace ordonnée par date de début puis par rang topologique calculé depuis le
  graphe BPMN.
- **Séparation refus métier / panne technique** : les codes 404, 409 et 400 deviennent des variables de refus,
  les 5xx, timeouts et connexions refusées lèvent une `BpmnError("ERREUR_SERVICE")` interceptée par les
  événements d'erreur bornés.
- **springdoc OpenAPI 2.8.9** pour `/v3/api-docs` et Swagger UI de l'orchestrateur.
- **Port 8084** pour l'orchestrateur, l'API UniShop occupant le port 8083.

## Processus BPMN

| Élément | Type | Rôle |
| --- | --- | --- |
| `debutCommande` | Événement de départ | Reçoit `produitId`, `nom`, `email`, `quantite` |
| `verifierProduit` | Activité de service | `GET /api/produits/{id}` ; un 404 positionne `produitExiste = false` |
| `gwProduit` | Passerelle exclusive | `${produitExiste}` : suite, ou `finProduitIntrouvable` |
| `gwStock` | Passerelle exclusive | `${stockDisponible >= quantite}` : création, ou `notifierRefus` |
| `creerCommande` | Activité de service | `POST /api/commandes` ; 409, 404 et 400 deviennent des refus métier |
| `gwCommande` | Passerelle exclusive | `${commandeCreee}` : vérification, ou `notifierRefus` |
| `verifierCommande` | Activité de service | `GET /api/commandes/{id}` puis `GET /api/produits/{id}` pour le stock restant |
| `notifierClient` | Activité de service | Prépare la notification de confirmation (simulée) |
| `notifierRefus` | Activité de service | Prépare la notification de refus (simulée) |
| `finConfirmee`, `finRefusee`, `finProduitIntrouvable`, `finServiceIndisponible` | Événements de fin | Statuts `CONFIRMEE`, `REFUSEE`, `PRODUIT_INTROUVABLE`, `SERVICE_INDISPONIBLE` |
| `errServiceProduit`, `errServiceCommande`, `errServiceVerif` | Événements d'erreur bornés | Interceptent `ERREUR_SERVICE` et convergent vers `finServiceIndisponible` |

L'expression `${...}` des flux et les délégués `${verifierProduitDelegate}` et consorts sont définis dans
`src/main/resources/bpmn/processus-commande-unishop.bpmn`.

## API d'orchestration

| Méthode | Chemin | Codes | Rôle |
| --- | --- | --- | --- |
| POST | `/api/orchestration/commandes` | 201, 200, 400, 503 | Lancer le processus et retourner statut, trace, variables utiles |
| GET | `/api/orchestration/instances?limite=10` | 200 | Lister les dernières instances orchestrées |
| GET | `/api/orchestration/instances/{id}` | 200, 404 | Détail d'une instance : résultat, trace et variables |
| GET | `/api/orchestration/processus` | 200 | Définitions du processus déployées |
| GET | `/api/orchestration/sante` | 200 | Disponibilité et latence de l'API UniShop |

Exemple de lancement :

```bash
curl -i -X POST http://localhost:8084/api/orchestration/commandes \
  -H "Content-Type: application/json" \
  -d '{"produitId":2,"nom":"Ranim Koubaa","email":"ranim.koubaa@example.tn","quantite":1}'
```

## Tests

```bash
cd evaluation-3/UniShop_Orchestrateur_BPMN
mvn test
```

Résultat : **13 tests, 0 échec** dans `OrchestrateurIntegrationTest` (Spring Boot sur port aléatoire, H2 en
mémoire, stub HTTP local simulant UniShop et enregistrant les appels).

| Domaine | Tests |
| --- | --- |
| Déploiement | Processus présent, non suspendu |
| Nominal | Confirmation HTTP 201, montant, trace complète |
| Refus métier | Stock insuffisant sans `POST`, produit introuvable, conflit 409 après la passerelle |
| Pannes techniques | 503 sur `verifierProduit`, `creerCommande` et `verifierCommande`, chemins d'erreur bornés |
| Validation | HTTP 400 avec détails, aucun appel UniShop, aucune instance |
| Historique et santé | Liste et détail d'instances, 404 inconnu, santé disponible et indisponible |
| Documentation | Console `/console.html` et document OpenAPI servis |

## Correspondance captures / figures du rapport

| Figure | Fichier de capture | Contenu |
| --- | --- | --- |
| 1 | `05_swagger_unishop.png` | Swagger UI de l'API UniShop |
| 2 | `15_cockpit_diagramme_bpmn.png` | Diagramme BPMN déployé dans Camunda Cockpit |
| 3 | `11_swagger_orchestrateur.png` | Swagger UI de l'orchestrateur |
| 4 | `01_tests_maven.png` | Exécution des 13 tests Maven |
| 5 | `02_demarrage_orchestrateur.png` | Démarrage de l'orchestrateur sur le port 8084 |
| 6 | `03_moteur_camunda_engine_rest.png` | Moteur Camunda et processus déployé en REST |
| 7 | `04_stock_uni_shop_avant.png` | Stock et commandes d'UniShop avant les scénarios |
| 8 | `06_console_accueil.png` | Console d'orchestration à l'ouverture |
| 9 | `07_scenario_nominal.png` | Scénario nominal : commande confirmée et trace |
| 10 | `18_verification_commande_stock.png` | Commande n°3 et stock restant dans UniShop |
| 11 | `08_scenario_stock_insuffisant.png` | Scénario stock insuffisant |
| 12 | `09_scenario_produit_introuvable.png` | Scénario produit introuvable |
| 13 | `17_curl_service_indisponible.png` | Panne UniShop : santé indisponible, POST 503 et trace d'erreur |
| 14 | `10_scenario_service_indisponible.png` | Console après la panne de l'API UniShop |
| 15 | `12_console_historique_complet.png` | Historique complet de la console |
| 16 | `19_curl_validation_400.png` | Validation 400 de l'API d'orchestration |
| 17 | `20_api_instances_historique.png` | Instances orchestrées vues par l'API |
| 18 | `22_camunda_rest_historique.png` | Historique des instances et activités via l'API Camunda |
| 19 | `21_journal_orchestrateur.png` | Journal des appels de services de l'orchestrateur |
| 20 | `13_cockpit_tableau_bord.png` | Tableau de bord Camunda Cockpit |
| 21 | `14_cockpit_processus.png` | Liste des processus dans Camunda Cockpit |
| 22 | `16_cockpit_deploiement.png` | Dépôt, ressource BPMN et diagramme dans Cockpit |

## Journaux fournis

- `logs/orchestrateur-2026-12-18.log` : démarrage, déploiement du processus et journal des quatre scénarios
  réels (commande n°3, stock insuffisant, produit introuvable, panne UniShop).
- `logs/unishop-rest-2026-12-18.log` : redémarrage de l'API UniShop après la panne simulée.
- `logs/tests-maven-2026-12-18.log` : sortie complète de `mvn -B test` sur l'état final du code.

## Difficultés rencontrées et solutions

| Difficulté | Manifestation | Solution |
| --- | --- | --- |
| Double déploiement | Deux définitions créées au démarrage | Motif limité à `classpath:/bpmn/*.bpmn` dans `application.yml` |
| Ordre de la trace | Activités au même horodatage | Tri secondaire par rang topologique du graphe BPMN |
| Instance terminée | Le résultat n'est plus dans le service d'exécution | Reconstruction depuis `HistoryService` (historique complet) |
| Refus ou panne | Codes HTTP et exceptions mélangés | Exceptions typées et `BpmnError` vers les événements d'erreur bornés |
| Conflit de stock | Stock modifié entre la passerelle et le `POST` | Un 409 du `POST` mène aussi à `notifierRefus` |
| Accents des journaux | Console Windows non UTF-8 | `logging.charset.console/file: UTF-8` |
| Tests sans API réelle | Dépendance à l'évaluation 2 | Stub HTTP local dans les tests d'intégration |
| Historique dans Cockpit | Redirection d'une instance terminée | Consultation via `/engine-rest/history` et la console |

## Relancer l'orchestrateur

Prérequis : JDK 17 ou supérieur (JDK 21 utilisé), Maven 3.9+, MariaDB avec la base `unishop_db` et l'API UniShop
de l'évaluation 2 (port 8083).

```bash
# 1. Démarrer l'API UniShop (évaluation 2)
cd evaluation-2/UniShop_REST
java -jar target/unishop-rest-2.0.0.jar

# 2. Construire et tester l'orchestrateur
cd evaluation-3/UniShop_Orchestrateur_BPMN
mvn clean test
mvn package

# 3. Démarrer l'orchestrateur (ou utiliser le JAR déjà fourni dans target/)
java -jar target/unishop-orchestrateur-bpmn-3.0.0.jar

# 4. Points d'accès
# Console            : http://localhost:8084/console.html
# Swagger UI         : http://localhost:8084/swagger-ui.html
# API orchestration  : http://localhost:8084/api/orchestration/processus
# Santé UniShop      : http://localhost:8084/api/orchestration/sante
# Moteur Camunda     : http://localhost:8084/engine-rest/engine
# Camunda Cockpit    : http://localhost:8084/camunda/app/cockpit/default/  (demo / demo)
```

Configuration dans `src/main/resources/application.yml` :

- Port HTTP : `8084`, URL de l'API UniShop : `http://localhost:8083` (section `unishop.api`).
- Base du moteur : `jdbc:h2:file:./data/camunda-db;DB_CLOSE_ON_EXIT=FALSE` (supprimer `data/` réinitialise
  l'historique et les déploiements).
- Compte Cockpit : `demo` / `demo`.
- Délais HTTP sortants : `connect-timeout-ms: 3000`, `read-timeout-ms: 8000`.

## Environnement de test

- Windows 11, JDK 21.0.11, Apache Maven 3.9.9.
- MariaDB 10.4 sur le port 3306, base `unishop_db`.
- API UniShop (évaluation 2) : Spring Boot 3.5.6, port 8083.
- Orchestrateur : Spring Boot 3.5.6, Camunda Platform 7.24.0, H2, springdoc OpenAPI 2.8.9, port 8084.
- Google Chrome (console, Cockpit, export PDF), Puppeteer (captures navigateur), PowerShell et `curl.exe`.
