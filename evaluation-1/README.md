# Évaluation 1 : déploiement de UniShop sur Apache Tomcat 11

Compte rendu complet : [`compte-rendu/Compte_Rendu_Evaluation1_Deploiement_UniShop_Ranim_Koubaa.pdf`](compte-rendu/Compte_Rendu_Evaluation1_Deploiement_UniShop_Ranim_Koubaa.pdf)
(versions DOCX et HTML dans le même dossier).

## Contenu

```text
evaluation-1/
├── UniShop.war                       # archive fournie au départ, non modifiée
├── UniShop_Servlets_JSP_MySQL/       # sources Maven corrigées
│   ├── database/unishop_db.sql       # création de la base et des données
│   ├── src/...                       # servlets, DAO, JSP, db.properties
│   ├── pom.xml
│   └── target/UniShop.war            # WAR reconstruit (7 689 122 octets)
└── compte-rendu/
    ├── Compte_Rendu_Evaluation1_Deploiement_UniShop_Ranim_Koubaa.pdf
    ├── Compte_Rendu_Evaluation1_Deploiement_UniShop_Ranim_Koubaa.docx
    ├── compte_rendu_evaluation1_Ranim_Koubaa.html
    ├── captures/                     # 24 captures (terminal et navigateur)
    └── logs/                         # journaux Tomcat du 17/12/2026
```

## Corrections apportées aux sources

Deux fichiers ont été modifiés par rapport à l'arborescence fournie :

1. `src/main/java/tn/unishop/web/CommandeServlet.java`, ligne 34 : l'expression régulière de validation de
   l'e-mail utilise maintenant des antislashs correctement échappés pour un littéral Java :
   `"^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"`. La version d'origine (`\s` et `\.` seuls) provoquait une erreur de
   compilation `illegal escape character`.
2. `src/main/resources/db.properties` : le mot de passe `CHANGE_ME` a été remplacé par `unishop123` pour
   correspondre au compte MySQL local `unishop_user` créé pour le test.

Aucune autre modification n'a été apportée au code de l'application.

## Correspondance captures / figures du rapport

| Figure | Fichier de capture | Contenu |
| --- | --- | --- |
| 1 | `01_outils_environnement.png` | Versions Java, Maven, MariaDB, Tomcat, ports 8081 et 3306 |
| 2 | `02_creation_base.png` | Création de la base `unishop_db`, tables et produits |
| 3 | `03_utilisateur_droits.png` | Compte `unishop_user`, droits et refus du `DROP DATABASE` |
| 4 | `04_war_fourni.png` | Contenu du WAR fourni, `db.properties`, README |
| 5 | `05_erreur_driver_manquant.png` | HTTP 500 et `ClassNotFoundException` du pilote MySQL |
| 6 | `06_erreur_acces_refuse.png` | HTTP 500 et `Access denied` pour `unishop_user` |
| 7 | `07_erreur_nosuchmethod.png` | Mot de passe corrigé dans le WAR puis `NoSuchMethodError` |
| 8 | `08_incompatibilite_servlet.png` | Comparaison `javap` de la signature de `forward` |
| 9 | `09_erreur_compilation_source.png` | Échec Maven `illegal escape character` |
| 10 | `10_build_war_reconstruit.png` | Build Maven réussi et contenu de `WEB-INF/lib` |
| 11 | `11_deploiement_war_reconstruit.png` | Déploiement du WAR reconstruit et HTTP 200 |
| 12 | `12_navigateur_catalogue.png` | Catalogue des produits |
| 13 | `13_navigateur_recherche.png` | Recherche « Accessoires » |
| 14 | `14_navigateur_detail_produit.png` | Fiche détail d'un produit |
| 15 | `15_navigateur_formulaire_commande.png` | Formulaire de commande rempli |
| 16 | `16_navigateur_confirmation.png` | Confirmation de la commande #1 |
| 17 | `17_bdd_apres_commandes.png` | Tables après les commandes |
| 18 | `18_navigateur_stock_insuffisant.png` | Message « Stock insuffisant... » |
| 19 | `24_navigateur_email_invalide.png` | Message de validation de l'e-mail |
| 20 | `19_tests_curl_statuts.png` | Codes HTTP 200, 404 et 400 |
| 21 | `20_panne_bdd_500.png` | Panne MySQL : HTTP 500 et `Connection refused` |
| 22 | `21_retour_normal.png` | Redémarrage de MySQL et retour à HTTP 200 |
| 23 | `22_logs_acces.png` | Journal des accès HTTP de Tomcat |
| 24 | `23_tomcat_manager.png` | Tomcat Manager avec `/UniShop` fonctionnelle |

## Journaux fournis

- `logs/catalina.2026-12-17.log` : démarrages, déploiements et arrêts de Tomcat.
- `logs/localhost.2026-12-17.log` : erreurs applicatives (pilote, accès MySQL, `NoSuchMethodError`, panne MySQL).
- `logs/localhost_access_log.2026-12-17.txt` : requêtes HTTP avec code de statut et taille de réponse.

## Environnement de test

- Windows 11, JDK 21.0.11, Apache Maven 3.9.9
- MariaDB 10.4.32 sur le port 3306
- Apache Tomcat 11.0.27 sur le port HTTP 8081
- MySQL Connector/J 9.4.0
- Google Chrome pour les captures navigateur, PowerShell et `curl.exe` pour les captures terminal
