# Évaluation 4 : architecture microservices de UniShop

Compte rendu complet : [`compte-rendu/Compte_Rendu_Evaluation4_Microservices_UniShop_Ranim_Koubaa.pdf`](compte-rendu/Compte_Rendu_Evaluation4_Microservices_UniShop_Ranim_Koubaa.pdf)
(versions DOCX et HTML dans le même dossier).

UniShop est découpé en trois services métier autonomes et une passerelle, chacun dans son propre module
Maven Spring Boot. Chaque service métier possède sa base MariaDB 10.11 et n'accède jamais aux tables des
autres. La création d'une commande est une **saga orchestrée avec compensation** : lecture du produit,
création locale de la commande `EN_ATTENTE`, réservation idempotente du stock, puis confirmation ou
annulation. Si la confirmation échoue après une réservation réussie, `commande-service` libère la
réservation par `DELETE /api/stocks/reservations/{reference}` et le stock revient à sa valeur initiale.

## Contenu

```text
evaluation-4/
  UniShop_Microservices/                  # projet Maven multi-modules tn.unishop:unishop-microservices:4.0.0
    pom.xml                               # agrégateur Spring Boot 3.5.6, Spring Cloud 2025.0.2, springdoc 2.8.9
    docker-compose.yml                    # 3 bases MariaDB 10.11 + 4 services Spring Boot
    docker-compose.compensation.yml       # profil de démonstration : échec forcé de la confirmation
    docker/db-produit/init.sql            # catalogue initial (4 produits)
    docker/db-stock/init.sql              # stock initial 12 / 40 / 25 / 18
    docker/db-commande/init.sql           # tables client, commande, ligne_commande
    produit-service/                      # port 8085, base unishop_produit
    stock-service/                        # port 8087, base unishop_stock
    commande-service/                     # port 8086, base unishop_commande, orchestration de la saga
    passerelle-service/                   # port 8088, Spring Cloud Gateway, console statique, santé agrégée
    deploy/                               # lire-json.py, lire-journal.py et payloads de démonstration
  compte-rendu/
    Compte_Rendu_Evaluation4_Microservices_UniShop_Ranim_Koubaa.pdf
    Compte_Rendu_Evaluation4_Microservices_UniShop_Ranim_Koubaa.docx
    compte_rendu_evaluation4_Ranim_Koubaa.html
    captures/                             # 27 captures réelles + 3 schémas = 30 visuels
    logs/                                 # tests Maven, build JAR, Docker Compose, traces de la saga
      services/                           # journaux des quatre services applicatifs
      preuves/                            # réponses JSON et payloads de démonstration
```

Les quatre archives exécutables finales sont conservées dans `UniShop_Microservices/*/target/*.jar` :
`produit-service.jar` (33 884 700 octets), `stock-service.jar` (33 896 085 octets), `commande-service.jar`
(33 909 197 octets) et `passerelle-service.jar` (38 859 562 octets, reconstruit après la correction de la
console décrite dans le rapport).

## Architecture

| Module | Port hôte | Base MariaDB | Rôle |
| --- | --- | --- | --- |
| `produit-service` | 8085 | `unishop_produit` | Catalogue en lecture seule, recherche par terme |
| `stock-service` | 8087 | `unishop_stock` | Stock, réservations idempotentes, libérations |
| `commande-service` | 8086 | `unishop_commande` | Clients, commandes, lignes, orchestration de la saga |
| `passerelle-service` | 8088 | aucune | Routage `/api/produits/**`, `/api/stocks/**`, `/api/commandes/**`, console et santé agrégée |

La pile Docker Compose s'appelle `unishop-eval4` : trois conteneurs `mariadb:10.11` sans port publié sur
l'hôte, quatre conteneurs applicatifs construits sur `eclipse-temurin:21-jre-alpine`, trois volumes nommés
`unishop-eval4-db-*` et le réseau bridge `unishop-eval4-net`.

## Lancer la pile

Prérequis : JDK 17 ou supérieur, Maven 3.9+, Docker avec Docker Compose.

```bash
cd evaluation-4/UniShop_Microservices

# 1. Tests d'intégration des quatre modules (26 tests)
mvn -B test

# 2. Construction des JAR, des images et démarrage des sept conteneurs
mvn -B -DskipTests clean package
docker compose up -d --build
docker compose ps

# 3. Remise à zéro complète (conteneurs, volumes nommés et réseau)
docker compose down -v --remove-orphans
```

Points d'accès :

- Console de démonstration : http://localhost:8088/
- Santé agrégée : http://localhost:8088/api/passerelle/services
- Swagger produit : http://localhost:8085/swagger-ui.html
- Swagger stock : http://localhost:8087/swagger-ui.html
- Swagger commande : http://localhost:8086/swagger-ui.html
- Routes de la passerelle : http://localhost:8088/actuator/gateway/routes

## Démonstration de la saga et de la compensation

```bash
# Commande nominale via la passerelle
curl -X POST http://localhost:8088/api/commandes \
  -H "Content-Type: application/json" \
  -d '{"produitId":2,"nom":"Ranim Koubaa","email":"ranim.koubaa@unishop.tn","quantite":2}'

# Panne réelle du service stock (la commande est annulée pour SERVICE_INDISPONIBLE, HTTP 503)
docker compose stop stock-service
curl -X POST http://localhost:8088/api/commandes \
  -H "Content-Type: application/json" \
  -d '{"produitId":3,"nom":"Ranim Koubaa","email":"ranim.koubaa@unishop.tn","quantite":1}'
docker compose start stock-service

# Compensation : échec forcé de la confirmation après réservation
docker compose -f docker-compose.yml -f docker-compose.compensation.yml up -d commande-service
curl -X POST http://localhost:8088/api/commandes \
  -H "Content-Type: application/json" \
  -d '{"produitId":4,"nom":"Ranim Koubaa","email":"ranim.koubaa@unishop.tn","quantite":3}'
curl http://localhost:8088/api/stocks/reservations/CMD-6

# Retour au fonctionnement normal
docker compose up -d commande-service
```

Le numéro de la réservation libérée dépend de l'identifiant de la commande créée. Après la
compensation, la commande est `ANNULEE` avec le motif `ECHEC_CONFIRMATION`, sa colonne `reservation_ref`
reste nulle, la réservation correspondante passe à `LIBEREE` dans `unishop_stock` et le stock est
recrédité.

Pour lire les journaux de la saga :

```bash
docker compose logs --no-log-prefix commande-service | python deploy/lire-journal.py 20
docker compose logs --no-log-prefix commande-service | python deploy/lire-journal.py 7
```

## Tests automatisés

`mvn -B test` exécute 26 tests d'intégration : 4 pour `produit-service`, 8 pour `stock-service` (dont
l'idempotence, la libération et 25 réservations concurrentes sur 18 unités), 9 pour `commande-service`
(dont la compensation) et 5 pour `passerelle-service`. Le rapport détaille chaque scénario et présente
les 30 visuels du dossier `captures/` (27 captures réelles et 3 schémas).

## Journaux et preuves

Le dossier `compte-rendu/logs/` contient les journaux réels utilisés dans le rapport :

- `01_tests_maven.log` et `02_build_jars.log` : sorties Maven complètes ;
- `03_docker_compose_up.log` : construction des images et démarrage des conteneurs ;
- `04` à `07`, `15`, `17` à `23`, `25` à `27` : sorties des commandes de démonstration ;
- `services/` : journaux des quatre services applicatifs ;
- `preuves/` : réponses JSON et payloads de démonstration.
