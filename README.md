# UniShop - Évaluations d'Architecture Logicielle

Dépôt des évaluations du cours d'Architecture Logicielle (IIT).
Travail réalisé par **Ranim Koubaa**, Génie Informatique, 2e année.

## Évaluation 1 : déploiement de l'application UniShop sur Tomcat 11

Cette évaluation consiste à déployer l'application Web Java **UniShop** (Servlets, JSP, JDBC, MySQL, sans Spring)
sur Apache Tomcat 11, à vérifier son fonctionnement réel et à analyser les difficultés de déploiement.

Le WAR fourni au départ ne fonctionne pas tel quel sur Tomcat 11 : il cumule un pilote JDBC absent, un mot de
passe MySQL non renseigné (`CHANGE_ME`) et une incompatibilité binaire avec l'API Jakarta Servlet 6.1
(`NoSuchMethodError` sur `RequestDispatcher.forward`). Après recompilation des sources corrigées avec Maven,
le WAR reconstruit se déploie et l'application répond correctement.

### Livrables

| Élément | Chemin |
| --- | --- |
| Rapport (PDF) | [`evaluation-1/compte-rendu/Compte_Rendu_Evaluation1_Deploiement_UniShop_Ranim_Koubaa.pdf`](evaluation-1/compte-rendu/Compte_Rendu_Evaluation1_Deploiement_UniShop_Ranim_Koubaa.pdf) |
| Rapport (DOCX) | [`evaluation-1/compte-rendu/Compte_Rendu_Evaluation1_Deploiement_UniShop_Ranim_Koubaa.docx`](evaluation-1/compte-rendu/Compte_Rendu_Evaluation1_Deploiement_UniShop_Ranim_Koubaa.docx) |
| Rapport (source HTML) | [`evaluation-1/compte-rendu/compte_rendu_evaluation1_Ranim_Koubaa.html`](evaluation-1/compte-rendu/compte_rendu_evaluation1_Ranim_Koubaa.html) |
| Captures (24 images) | [`evaluation-1/compte-rendu/captures/`](evaluation-1/compte-rendu/captures/) |
| Journaux Tomcat | [`evaluation-1/compte-rendu/logs/`](evaluation-1/compte-rendu/logs/) |
| Sources corrigées | [`evaluation-1/UniShop_Servlets_JSP_MySQL/`](evaluation-1/UniShop_Servlets_JSP_MySQL/) |
| WAR fourni (non modifié) | [`evaluation-1/UniShop.war`](evaluation-1/UniShop.war) |
| WAR reconstruit | [`evaluation-1/UniShop_Servlets_JSP_MySQL/target/UniShop.war`](evaluation-1/UniShop_Servlets_JSP_MySQL/target/UniShop.war) |

Le détail de l'évaluation, la correspondance entre les captures et les figures du rapport et les corrections
apportées aux sources sont décrits dans [`evaluation-1/README.md`](evaluation-1/README.md).

### Difficultés rencontrées et solutions

| Difficulté | Manifestation | Solution |
| --- | --- | --- |
| Port HTTP | `server.xml` écoute sur 8081, le README indique 8080 | Adapter l'URL de test avec le port réel |
| Pilote JDBC absent | HTTP 500, `ClassNotFoundException: com.mysql.cj.jdbc.Driver` | Copie du pilote dans `lib/` de Tomcat pour le WAR fourni, puis inclusion via Maven dans le WAR reconstruit |
| Accès MySQL refusé | HTTP 500, `Access denied for user 'unishop_user'@'localhost'` | Renseigner le mot de passe dans `db.properties` (sources et WAR) |
| Incompatibilité Servlet | HTTP 500, `NoSuchMethodError` sur `RequestDispatcher.forward(HttpServletRequest, HttpServletResponse)` | Reconstruire le WAR avec `jakarta.servlet-api 6.1.0` en portée `provided` |
| Compilation des sources | `CommandeServlet.java:[34,99] illegal escape character` | Doubler les antislashs de l'expression régulière de validation des e-mails |
| Panne MySQL | HTTP 500, `ConnectException: Connection refused` | Redémarrer MySQL, l'application reprend automatiquement |
| Validation métier | Stock insuffisant, e-mail invalide | Contrôles côté serveur, formulaire réaffiché avec message d'erreur |

## Reproduire le déploiement

Prérequis : JDK 17 ou supérieur, Maven 3.9+, MySQL ou MariaDB, Apache Tomcat 11.

```bash
# 1. Créer la base et les données
mysql -u root --default-character-set=utf8mb4 < evaluation-1/UniShop_Servlets_JSP_MySQL/database/unishop_db.sql

# 2. Créer le compte applicatif
mysql -u root -e "CREATE USER IF NOT EXISTS 'unishop_user'@'localhost' IDENTIFIED BY 'unishop123'; GRANT SELECT, INSERT, UPDATE, DELETE ON unishop_db.* TO 'unishop_user'@'localhost'; FLUSH PRIVILEGES;"

# 3. Construire le WAR
cd evaluation-1/UniShop_Servlets_JSP_MySQL
mvn clean package

# 4. Déployer
cp target/UniShop.war <TOMCAT_HOME>/webapps/UniShop.war
<TOMCAT_HOME>/bin/startup.bat

# 5. Ouvrir dans le navigateur (adapter le port au connecteur de votre server.xml, 8081 dans ce rapport)
http://localhost:8081/UniShop/produits
```

Remarque : le mot de passe `unishop123` est celui de l'environnement pédagogique local. Il doit être changé
pour tout autre déploiement.

## Évaluation 2 : refactoring et API REST de UniShop

L'application UniShop de l'évaluation 1 (Servlets, JSP, JDBC) est refactorisée en une application
Spring Boot en couches (contrôleurs REST, services, repositories, DTO, gestion centralisée des erreurs)
qui expose une API REST JSON pour le catalogue et la prise de commande. La création d'une commande est
transactionnelle et protège le stock (`SELECT ... FOR UPDATE`). L'API est documentée avec OpenAPI et
Swagger UI, testée par 29 tests automatisés (MockMvc + H2, Mockito) et consommée par une interface web
statique en `fetch`.

### Livrables

| Élément | Chemin |
| --- | --- |
| Rapport (PDF) | [`evaluation-2/compte-rendu/Compte_Rendu_Evaluation2_Refactoring_API_REST_UniShop_Ranim_Koubaa.pdf`](evaluation-2/compte-rendu/Compte_Rendu_Evaluation2_Refactoring_API_REST_UniShop_Ranim_Koubaa.pdf) |
| Rapport (DOCX) | [`evaluation-2/compte-rendu/Compte_Rendu_Evaluation2_Refactoring_API_REST_UniShop_Ranim_Koubaa.docx`](evaluation-2/compte-rendu/Compte_Rendu_Evaluation2_Refactoring_API_REST_UniShop_Ranim_Koubaa.docx) |
| Rapport (source HTML) | [`evaluation-2/compte-rendu/compte_rendu_evaluation2_Ranim_Koubaa.html`](evaluation-2/compte-rendu/compte_rendu_evaluation2_Ranim_Koubaa.html) |
| Captures (26 images) | [`evaluation-2/compte-rendu/captures/`](evaluation-2/compte-rendu/captures/) |
| Journaux applicatifs | [`evaluation-2/compte-rendu/logs/`](evaluation-2/compte-rendu/logs/) |
| Sources refactorisées | [`evaluation-2/UniShop_REST/`](evaluation-2/UniShop_REST/) |
| JAR exécutable | [`evaluation-2/UniShop_REST/target/unishop-rest-2.0.0.jar`](evaluation-2/UniShop_REST/target/unishop-rest-2.0.0.jar) |

Le détail de l'architecture, des endpoints, des tests et la correspondance entre les captures et les
figures du rapport sont décrits dans [`evaluation-2/README.md`](evaluation-2/README.md).

### Lancer l'API

```bash
# La base unishop_db créée pour l'évaluation 1 est réutilisée
cd evaluation-2/UniShop_REST
mvn test
java -jar target/unishop-rest-2.0.0.jar

# Interface web :    http://localhost:8083/
# Swagger UI :       http://localhost:8083/swagger-ui.html
# Catalogue JSON :   http://localhost:8083/api/produits
```

## Évaluation 3 : architecture orientée services et orchestration BPMN de UniShop

L'API REST de l'évaluation 2 est réutilisée telle quelle comme fournisseur de services Web. Un orchestrateur
Spring Boot embarque **Camunda Platform 7.24.0** et exécute le processus BPMN 2.0 exécutable
`processus-commande-unishop` : vérification du produit, contrôle du stock, création de la commande, vérification
et notification, avec passerelles exclusives et événements d'erreur bornés vers `finServiceIndisponible`. Un
client REST unique (`UniShopClient`) médiatise les appels et distingue les refus métier (404, 409, 400) des
pannes techniques (5xx, timeout, connexion refusée). Le projet inclut une console d'orchestration, une API
documentée avec OpenAPI, 13 tests d'intégration avec un stub HTTP local et une démonstration réelle avec Camunda
Cockpit.

### Livrables

| Élément | Chemin |
| --- | --- |
| Rapport (PDF) | [`evaluation-3/compte-rendu/Compte_Rendu_Evaluation3_Orchestration_BPMN_UniShop_Ranim_Koubaa.pdf`](evaluation-3/compte-rendu/Compte_Rendu_Evaluation3_Orchestration_BPMN_UniShop_Ranim_Koubaa.pdf) |
| Rapport (DOCX) | [`evaluation-3/compte-rendu/Compte_Rendu_Evaluation3_Orchestration_BPMN_UniShop_Ranim_Koubaa.docx`](evaluation-3/compte-rendu/Compte_Rendu_Evaluation3_Orchestration_BPMN_UniShop_Ranim_Koubaa.docx) |
| Rapport (source HTML) | [`evaluation-3/compte-rendu/compte_rendu_evaluation3_Ranim_Koubaa.html`](evaluation-3/compte-rendu/compte_rendu_evaluation3_Ranim_Koubaa.html) |
| Captures (22 images) | [`evaluation-3/compte-rendu/captures/`](evaluation-3/compte-rendu/captures/) |
| Journaux | [`evaluation-3/compte-rendu/logs/`](evaluation-3/compte-rendu/logs/) |
| Sources de l'orchestrateur | [`evaluation-3/UniShop_Orchestrateur_BPMN/`](evaluation-3/UniShop_Orchestrateur_BPMN/) |
| JAR exécutable | [`evaluation-3/UniShop_Orchestrateur_BPMN/target/unishop-orchestrateur-bpmn-3.0.0.jar`](evaluation-3/UniShop_Orchestrateur_BPMN/target/unishop-orchestrateur-bpmn-3.0.0.jar) |

Le détail du processus BPMN, des endpoints, des tests et la correspondance entre les captures et les figures du
rapport sont décrits dans [`evaluation-3/README.md`](evaluation-3/README.md).

### Lancer l'orchestrateur

```bash
# 1. Démarrer l'API UniShop (évaluation 2) sur le port 8083
cd evaluation-2/UniShop_REST
java -jar target/unishop-rest-2.0.0.jar

# 2. Construire, tester et démarrer l'orchestrateur sur le port 8084
cd evaluation-3/UniShop_Orchestrateur_BPMN
mvn clean test
java -jar target/unishop-orchestrateur-bpmn-3.0.0.jar

# Console d'orchestration : http://localhost:8084/console.html
# Swagger UI :              http://localhost:8084/swagger-ui.html
# Camunda Cockpit :         http://localhost:8084/camunda/app/cockpit/default/  (demo / demo)
```

## Évaluation 4 : architecture microservices de UniShop

UniShop est découpé en trois services métier autonomes (`produit-service`, `stock-service`,
`commande-service`) et une passerelle Spring Cloud Gateway (`passerelle-service`). Chaque service métier
possède sa propre base MariaDB 10.11 et expose un contrat REST documenté par OpenAPI. La création d'une
commande est une saga orchestrée avec compensation : lecture du produit, commande locale `EN_ATTENTE`,
réservation idempotente du stock, puis confirmation ou annulation. En cas d'échec de la confirmation
après réservation, la réservation est libérée par `DELETE /api/stocks/reservations/{reference}` et
le stock est recrédité. La pile complète comprend sept conteneurs Docker Compose (quatre services et trois
bases), 26 tests d'intégration et une console de démonstration servie par la passerelle sur le port 8088.

### Livrables

| Élément | Chemin |
| --- | --- |
| Rapport (PDF) | [`evaluation-4/compte-rendu/Compte_Rendu_Evaluation4_Microservices_UniShop_Ranim_Koubaa.pdf`](evaluation-4/compte-rendu/Compte_Rendu_Evaluation4_Microservices_UniShop_Ranim_Koubaa.pdf) |
| Rapport (DOCX) | [`evaluation-4/compte-rendu/Compte_Rendu_Evaluation4_Microservices_UniShop_Ranim_Koubaa.docx`](evaluation-4/compte-rendu/Compte_Rendu_Evaluation4_Microservices_UniShop_Ranim_Koubaa.docx) |
| Rapport (source HTML) | [`evaluation-4/compte-rendu/compte_rendu_evaluation4_Ranim_Koubaa.html`](evaluation-4/compte-rendu/compte_rendu_evaluation4_Ranim_Koubaa.html) |
| Captures et schémas (30 visuels) | [`evaluation-4/compte-rendu/captures/`](evaluation-4/compte-rendu/captures/) |
| Journaux et preuves | [`evaluation-4/compte-rendu/logs/`](evaluation-4/compte-rendu/logs/) |
| Projet microservices | [`evaluation-4/UniShop_Microservices/`](evaluation-4/UniShop_Microservices/) |
| JAR produit | [`evaluation-4/UniShop_Microservices/produit-service/target/produit-service.jar`](evaluation-4/UniShop_Microservices/produit-service/target/produit-service.jar) |
| JAR stock | [`evaluation-4/UniShop_Microservices/stock-service/target/stock-service.jar`](evaluation-4/UniShop_Microservices/stock-service/target/stock-service.jar) |
| JAR commande | [`evaluation-4/UniShop_Microservices/commande-service/target/commande-service.jar`](evaluation-4/UniShop_Microservices/commande-service/target/commande-service.jar) |
| JAR passerelle | [`evaluation-4/UniShop_Microservices/passerelle-service/target/passerelle-service.jar`](evaluation-4/UniShop_Microservices/passerelle-service/target/passerelle-service.jar) |

Le détail de l'architecture, des contrats REST, de la saga et des scénarios est décrit dans
[`evaluation-4/README.md`](evaluation-4/README.md).

### Lancer la pile microservices

```bash
cd evaluation-4/UniShop_Microservices
mvn -B test
mvn -B -DskipTests clean package
docker compose up -d --build
docker compose ps

# Console de démonstration : http://localhost:8088/
# Santé agrégée :         http://localhost:8088/api/passerelle/services
# Swagger produit :           http://localhost:8085/swagger-ui.html
# Swagger stock :             http://localhost:8087/swagger-ui.html
# Swagger commande :          http://localhost:8086/swagger-ui.html
```

## Évaluations suivantes

Les prochaines évaluations seront ajoutées dans ce dépôt au fur et à mesure.
