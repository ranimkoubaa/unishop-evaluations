# Évaluation 2 : refactoring et API REST de UniShop

Compte rendu complet : [`compte-rendu/Compte_Rendu_Evaluation2_Refactoring_API_REST_UniShop_Ranim_Koubaa.pdf`](compte-rendu/Compte_Rendu_Evaluation2_Refactoring_API_REST_UniShop_Ranim_Koubaa.pdf)
(versions DOCX et HTML dans le même dossier).

L'application UniShop initiale (Servlets, JSP, JDBC) a été refactorisée en une application Spring Boot en
couches exposant une API REST JSON. Les fonctionnalités de catalogue, de recherche, de détail et de commande
sont accessibles via HTTP et documentées avec OpenAPI / Swagger UI.

## Contenu

```text
evaluation-2/
├── UniShop_REST/                      # projet Maven refactorisé
│   ├── pom.xml
│   ├── src/main/java/tn/unishop/
│   │   ├── controller/                # ProduitController, CommandeController, GlobalExceptionHandler
│   │   ├── service/                   # ProduitService, CommandeService (règles métier, transactions)
│   │   ├── repository/                # interfaces + implémentations JDBC (JdbcTemplate)
│   │   ├── domain/                    # Produit, Commande, LigneCommande
│   │   ├── dto/                       # contrats JSON (requêtes, réponses, erreurs)
│   │   ├── exception/                 # exceptions métier typées
│   │   └── config/                    # OpenApiConfig
│   ├── src/main/resources/
│   │   ├── application.yml            # port 8083, datasource MySQL/MariaDB
│   │   └── static/                    # interface web de démonstration (HTML/CSS/JS, fetch)
│   ├── src/test/                      # 29 tests (MockMvc + H2, Mockito, gestionnaire d'erreurs)
│   └── target/unishop-rest-2.0.0.jar  # JAR exécutable construit
└── compte-rendu/
    ├── Compte_Rendu_Evaluation2_Refactoring_API_REST_UniShop_Ranim_Koubaa.pdf
    ├── Compte_Rendu_Evaluation2_Refactoring_API_REST_UniShop_Ranim_Koubaa.docx
    ├── compte_rendu_evaluation2_Ranim_Koubaa.html
    ├── captures/                      # 26 captures réelles (terminal et navigateur)
    └── logs/                          # journal applicatif du 18/12/2026
```

## Architecture

```text
Navigateur / client HTTP (curl, fetch, Swagger UI)
        |
        v
@RestController  (ProduitController, CommandeController)
        |
        v
@Service         (ProduitService, CommandeService)   règles métier, transactions
        |
        v
Repository       (ProduitRepository, CommandeRepository)   interfaces
        |
        v
JdbcTemplate     (JdbcProduitRepository, JdbcCommandeRepository)
        |
        v
MySQL / MariaDB  (Produit, Client, Commande, LigneCommande)
```

Principaux choix :

- **Spring Boot 3.5.6** (Java 17 cible, exécuté sur JDK 21.0.11) avec Tomcat embarqué et Maven 3.9.9.
- **JDBC / JdbcTemplate** pour rester proche du schéma SQL existant et du TP 1.
- **DTO et Jakarta Validation** pour un contrat JSON stable et des erreurs de validation structurées.
- **Transactions** : `CommandeService.creer()` est `@Transactional`, verrouille le produit avec
  `SELECT ... FOR UPDATE`, vérifie le stock et décrémente avec une condition `stock >= ?`.
- **Gestion centralisée des erreurs** dans `GlobalExceptionHandler` : 400, 404, 405, 409 et 503.
- **H2 en mémoire** pour les tests d'intégration, sans dépendre de MySQL.
- **springdoc OpenAPI 2.8.9** pour `/v3/api-docs` et Swagger UI.

## Endpoints

| Méthode | Chemin | Codes | Rôle |
| --- | --- | --- | --- |
| GET | `/api/produits` (`?q=`) | 200 | Lister ou rechercher les produits (nom ou catégorie) |
| GET | `/api/produits/{id}` | 200, 400, 404 | Détail d'un produit |
| POST | `/api/commandes` | 201, 400, 404, 409 | Créer une commande, mettre à jour le stock |
| GET | `/api/commandes` | 200 | Lister les commandes |
| GET | `/api/commandes/{id}` | 200, 400, 404 | Détail d'une commande avec ses lignes |
| GET | `/v3/api-docs` | 200 | Document OpenAPI 3.1 |
| GET | `/swagger-ui.html` | 200 | Interface Swagger UI |

Exemple de création de commande :

```bash
curl -i -X POST http://localhost:8083/api/commandes \
  -H "Content-Type: application/json" \
  -d '{"produitId":3,"nom":"Ranim Koubaa","email":"ranim.koubaa@example.tn","quantite":3}'
```

## Tests

```bash
cd evaluation-2/UniShop_REST
mvn test
```

Résultat : **29 tests, 0 échec**.

| Classe de test | Nombre | Couverture |
| --- | --- | --- |
| `UniShopApiIntegrationTest` | 18 | Catalogue, recherche, détail, création, stock insuffisant, validation, JSON mal formé, 404, 405, route inconnue |
| `CommandeServiceTest` | 4 | Création nominale, stock insuffisant, produit inexistant, échec de décrémentation |
| `ProduitServiceTest` | 5 | Liste, recherche vide, nettoyage du terme, produit trouvé et inexistant |
| `GlobalExceptionHandlerTest` | 2 | Panne de base et échec d'ouverture de transaction en 503 |

## Correspondance captures / figures du rapport

| Figure | Fichier de capture | Contenu |
| --- | --- | --- |
| 1 | `01_structure_initiale.png` | Structure du projet initial (Servlets, DAO, JSP) |
| 2 | `02_structure_refactorisee.png` | Structure en couches du projet REST |
| 3 | `03_avant_apres_code.png` | Comparaison du code avant / après refactoring |
| 4 | `04_tests_maven.png` | Exécution des 29 tests Maven |
| 5 | `05_package_jar.png` | Construction et contenu du JAR exécutable |
| 6 | `06_demarrage_application.png` | Démarrage sur le port 8083 et catalogue HTTP 200 |
| 7 | `07_api_catalogue.png` | `GET /api/produits` : quatre produits |
| 8 | `08_api_recherche.png` | Recherche, casse et échappement des jokers SQL |
| 9 | `09_api_detail_erreurs.png` | Détail produit, 404 et 400 |
| 10 | `10_api_commande_creee.png` | `POST /api/commandes` : 201, Location, 207,00 TND, stock 25 vers 22 |
| 11 | `11_api_stock_insuffisant.png` | Stock insuffisant : 409 et stock inchangé |
| 12 | `12_api_email_invalide.png` | E-mail invalide : 400 et détail du champ |
| 13 | `13_api_autres_erreurs.png` | JSON mal formé, 404, 405 et route inconnue |
| 14 | `14_api_commandes.png` | Liste des commandes et détail de la commande 2 |
| 15 | `15_openapi_documentation.png` | Résumé du document OpenAPI |
| 16 | `22_swagger_ui.png` | Interface Swagger UI |
| 17 | `23_swagger_execution.png` | Exécution de `GET /api/produits?q=Accessoires` depuis Swagger UI |
| 18 | `16_bdd_etat_final.png` | État final des tables MySQL |
| 19 | `17_interface_catalogue.png` | Interface web : catalogue |
| 20 | `18_interface_recherche.png` | Interface web : recherche « accessoires » |
| 21 | `19_interface_detail_formulaire.png` | Détail produit et formulaire de commande |
| 22 | `20_interface_confirmation.png` | Confirmation de la commande 1 (99,80 TND) |
| 23 | `21_interface_stock_mis_a_jour.png` | Stock de la Souris sans fil mis à jour à 38 |
| 24 | `24_panne_bdd_503.png` | Panne MySQL : port 3306 arrêté et réponse 503 |
| 25 | `25_retour_normal.png` | Redémarrage de MySQL et retour à HTTP 200 |
| 26 | `26_logs_application.png` | Extrait des journaux applicatifs (Hikari, erreur 503) |

## Journaux fournis

- `logs/unishop-rest-2026-12-18.log` : démarrage de l'application, initialisation du pool Hikari,
  invalidation des connexions pendant l'arrêt de MySQL et erreur d'accès à la base traduite en 503.

## Difficultés rencontrées et solutions

| Difficulté | Manifestation | Solution |
| --- | --- | --- |
| Import manquant | Échec de compilation sur `ProduitIntrouvableException` | Ajout de l'import dans `CommandeService` |
| Clés générées avec H2 | `The getKey method should only be used when a single key is returned` | `prepareStatement(sql, new String[]{"id"})` |
| Décalage d'une heure | API et MySQL différaient d'une heure | `connectionTimeZone=LOCAL` dans l'URL JDBC |
| Panne MySQL en 500 | `CannotCreateTransactionException` non interceptée | Ajout au gestionnaire 503 et deux tests dédiés |
| Ports occupés | 8080 et 8081 déjà utilisés | `server.port: 8083` |
| Accents | Risque de caractères incorrects | Base `utf8mb4`, URL `characterEncoding=utf8`, réponses JSON UTF-8 |
| Tests sans MySQL | Dépendance à un serveur local | Profil `test` avec H2 et scripts SQL rejoués avant chaque test |

## Relancer l'application

Prérequis : JDK 17 ou supérieur (JDK 21 utilisé), Maven 3.9+, MySQL ou MariaDB avec la base `unishop_db`
(le script `evaluation-1/UniShop_Servlets_JSP_MySQL/database/unishop_db.sql` crée le schéma et les données).

```bash
# 1. Construire et tester
cd evaluation-2/UniShop_REST
mvn clean test
mvn package

# 2. Démarrer l'API (ou utiliser le JAR déjà fourni dans target/)
java -jar target/unishop-rest-2.0.0.jar

# 3. Ouvrir l'interface, la documentation et l'API
http://localhost:8083/
http://localhost:8083/swagger-ui.html
http://localhost:8083/api/produits
```

Configuration par défaut dans `src/main/resources/application.yml` :

- URL : `jdbc:mysql://localhost:3306/unishop_db?useSSL=false&connectionTimeZone=LOCAL&allowPublicKeyRetrieval=true&characterEncoding=utf8`
- Utilisateur : `unishop_user` / `unishop123` (variables `DB_URL`, `DB_USER`, `DB_PASSWORD` possibles)
- Port HTTP : `8083`

## Environnement de test

- Windows 11, JDK 21.0.11, Apache Maven 3.9.9
- MariaDB 10.4 sur le port 3306, base `unishop_db`
- Spring Boot 3.5.6, Tomcat embarqué 10.1.46, HikariCP
- MySQL Connector/J 9.4.0, springdoc OpenAPI 2.8.9
- Google Chrome (captures navigateur et export PDF), Puppeteer (captures Swagger UI), PowerShell et `curl.exe`
