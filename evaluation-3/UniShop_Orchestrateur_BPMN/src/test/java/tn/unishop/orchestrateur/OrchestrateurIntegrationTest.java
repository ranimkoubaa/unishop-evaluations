package tn.unishop.orchestrateur;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests d'intégration de l'orchestrateur BPMN.
 * Un serveur HTTP léger simule le contrat de l'API UniShop (Évaluation 2) : il permet de vérifier
 * les quatre issues du processus (confirmation, stock insuffisant, produit introuvable, panne)
 * et de compter précisément les appels de services déclenchés par le moteur Camunda.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OrchestrateurIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @DynamicPropertySource
    static void proprietes(DynamicPropertyRegistry registry) {
        registry.add("unishop.api.base-url", () -> "http://127.0.0.1:" + StubUniShop.port());
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:unishop-eval3-test;DB_CLOSE_DELAY=-1");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("camunda.bpm.admin-user.id", () -> "demo");
        registry.add("camunda.bpm.admin-user.password", () -> "demo");
    }

    @BeforeEach
    void reinitialiserLeFournisseur() {
        StubUniShop.reinitialiser();
    }

    @Test
    void leProcessusBpmnEstDeployeDansLeMoteur() {
        ResponseEntity<String> reponse = restTemplate.getForEntity("/api/orchestration/processus", String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode processus = lire(reponse.getBody());
        assertThat(processus.isArray()).isTrue();
        assertThat(processus).isNotEmpty();
        assertThat(processus.get(0).get("cle").asText()).isEqualTo("processus-commande-unishop");
        assertThat(processus.get(0).get("version").asInt()).isGreaterThanOrEqualTo(1);
        assertThat(processus.get(0).get("suspendu").asBoolean()).isFalse();
    }

    @Test
    void commandeNominaleConfirmeeEtTracee() {
        ReponseAppel reponse = poster(requete(2, "Ranim Koubaa", "ranim.koubaa@example.tn", 2));

        assertThat(reponse.status()).isEqualTo(201);
        JsonNode resultat = reponse.corps();
        assertThat(resultat.get("statut").asText()).isEqualTo("CONFIRMEE");
        assertThat(resultat.get("motifRefus").isNull()).isTrue();
        assertThat(resultat.get("commandeId").asInt()).isEqualTo(101);
        assertThat(resultat.get("nomProduit").asText()).isEqualTo("Souris sans fil");
        assertThat(resultat.get("quantite").asInt()).isEqualTo(2);
        assertThat(resultat.get("prixUnitaire").decimalValue()).isEqualByComparingTo("49.90");
        assertThat(resultat.get("montantTotal").decimalValue()).isEqualByComparingTo("99.80");
        assertThat(resultat.get("stockDisponible").asInt()).isEqualTo(38);
        assertThat(resultat.get("stockRestant").asInt()).isEqualTo(36);
        assertThat(resultat.get("serviceUnishopDisponible").asBoolean()).isTrue();
        assertThat(resultat.get("nom").asText()).isEqualTo("Ranim Koubaa");
        assertThat(resultat.get("message").asText())
                .contains("Confirmation envoyée à Ranim Koubaa")
                .contains("commande n°101")
                .contains("99.80 TND");
        assertThat(resultat.get("processInstanceId").asText()).isNotBlank();
        assertThat(resultat.get("businessKey").asText()).startsWith("CMD-");
        assertThat(resultat.get("dureeMs").asLong()).isGreaterThanOrEqualTo(0);

        List<String> etapes = activites(resultat);
        assertThat(etapes).containsExactly(
                "debutCommande",
                "verifierProduit",
                "gwProduit",
                "gwStock",
                "creerCommande",
                "gwCommande",
                "verifierCommande",
                "notifierClient",
                "finConfirmee"
        );
        assertThat(StubUniShop.APPELS).containsExactly(
                "GET /api/produits/2",
                "POST /api/commandes",
                "GET /api/commandes/101",
                "GET /api/produits/2"
        );
        URI location = reponse.entetes().getLocation();
        assertThat(location).isNotNull();
        assertThat(location.toString()).endsWith("/api/orchestration/instances/" + resultat.get("processInstanceId").asText());
    }

    @Test
    void stockInsuffisantRefuseSansAppelerLaCreation() {
        ReponseAppel reponse = poster(requete(1, "Amélie Élève", "amelie.eleve@example.tn", 999));

        assertThat(reponse.status()).isEqualTo(200);
        JsonNode resultat = reponse.corps();
        assertThat(resultat.get("statut").asText()).isEqualTo("REFUSEE");
        assertThat(resultat.get("motifRefus").asText()).isEqualTo("STOCK_INSUFFISANT");
        assertThat(resultat.get("commandeId").isNull()).isTrue();
        assertThat(resultat.get("nomProduit").asText()).isEqualTo("Ordinateur portable");
        assertThat(resultat.get("stockDisponible").asInt()).isEqualTo(12);
        assertThat(resultat.get("message").asText())
                .contains("Stock insuffisant")
                .contains("quantité demandée 999")
                .contains("stock disponible 12");
        assertThat(activites(resultat)).contains("notifierRefus", "finRefusee");
        assertThat(activites(resultat)).doesNotContain("creerCommande", "verifierCommande", "notifierClient");
        assertThat(StubUniShop.APPELS).containsExactly("GET /api/produits/1");
    }

    @Test
    void produitIntrouvableTermineLeProcessusSansCreation() {
        ReponseAppel reponse = poster(requete(99, "Ranim Koubaa", "ranim.koubaa@example.tn", 1));

        assertThat(reponse.status()).isEqualTo(200);
        JsonNode resultat = reponse.corps();
        assertThat(resultat.get("statut").asText()).isEqualTo("PRODUIT_INTROUVABLE");
        assertThat(resultat.get("motifRefus").asText()).isEqualTo("PRODUIT_INTROUVABLE");
        assertThat(resultat.get("commandeId").isNull()).isTrue();
        assertThat(resultat.get("message").asText()).isEqualTo("Produit introuvable : id 99.");
        assertThat(activites(resultat)).containsExactly(
                "debutCommande", "verifierProduit", "gwProduit", "finProduitIntrouvable");
        assertThat(StubUniShop.APPELS).containsExactly("GET /api/produits/99");
    }

    @Test
    void serviceIndisponiblePendantLaVerificationDuProduitSuitLeCheminDErreur() {
        StubUniShop.panneProduit = true;

        ReponseAppel reponse = poster(requete(2, "Ranim Koubaa", "ranim.koubaa@example.tn", 1));

        assertThat(reponse.status()).isEqualTo(503);
        JsonNode resultat = reponse.corps();
        assertThat(resultat.get("statut").asText()).isEqualTo("SERVICE_INDISPONIBLE");
        assertThat(resultat.get("motifRefus").asText()).isEqualTo("SERVICE_INDISPONIBLE");
        assertThat(resultat.get("serviceUnishopDisponible").asBoolean()).isFalse();
        assertThat(resultat.get("message").asText())
                .contains("indisponible")
                .contains("HTTP 503");
        assertThat(activites(resultat)).containsExactly(
                "debutCommande", "verifierProduit", "errServiceProduit", "finServiceIndisponible");
        assertThat(StubUniShop.APPELS).containsExactly("GET /api/produits/2");
    }

    @Test
    void conflitDeStockDetecteParLApiApresLaPasserelleEstRefuse() {
        StubUniShop.conflitCreation = true;

        ReponseAppel reponse = poster(requete(2, "Ranim Koubaa", "ranim.koubaa@example.tn", 2));

        assertThat(reponse.status()).isEqualTo(200);
        JsonNode resultat = reponse.corps();
        assertThat(resultat.get("statut").asText()).isEqualTo("REFUSEE");
        assertThat(resultat.get("motifRefus").asText()).isEqualTo("STOCK_INSUFFISANT");
        assertThat(resultat.get("commandeId").isNull()).isTrue();
        assertThat(resultat.get("message").asText())
                .contains("Stock insuffisant")
                .contains("dernière unité");
        assertThat(activites(resultat)).contains("creerCommande", "gwCommande", "notifierRefus", "finRefusee");
        assertThat(activites(resultat)).doesNotContain("verifierCommande", "notifierClient", "finConfirmee");
        assertThat(StubUniShop.APPELS).containsExactly("GET /api/produits/2", "POST /api/commandes");
    }

    @Test
    void serviceIndisponiblePendantLaCreationSuitLeCheminDErreur() {
        StubUniShop.panneCreation = true;

        ReponseAppel reponse = poster(requete(2, "Ranim Koubaa", "ranim.koubaa@example.tn", 1));

        assertThat(reponse.status()).isEqualTo(503);
        JsonNode resultat = reponse.corps();
        assertThat(resultat.get("statut").asText()).isEqualTo("SERVICE_INDISPONIBLE");
        assertThat(resultat.get("commandeId").isNull()).isTrue();
        assertThat(activites(resultat)).contains("creerCommande", "errServiceCommande", "finServiceIndisponible");
        assertThat(activites(resultat)).doesNotContain("gwCommande", "notifierRefus", "finConfirmee");
        assertThat(StubUniShop.APPELS).containsExactly("GET /api/produits/2", "POST /api/commandes");
    }

    @Test
    void serviceIndisponiblePendantLaVerificationDeLaCommandeSuitLeCheminDErreur() {
        StubUniShop.panneVerification = true;

        ReponseAppel reponse = poster(requete(2, "Ranim Koubaa", "ranim.koubaa@example.tn", 1));

        assertThat(reponse.status()).isEqualTo(503);
        JsonNode resultat = reponse.corps();
        assertThat(resultat.get("statut").asText()).isEqualTo("SERVICE_INDISPONIBLE");
        assertThat(resultat.get("commandeId").asInt()).isEqualTo(101);
        assertThat(activites(resultat)).contains("creerCommande", "verifierCommande", "errServiceVerif", "finServiceIndisponible");
        assertThat(activites(resultat)).doesNotContain("notifierClient", "finConfirmee");
        assertThat(StubUniShop.APPELS).containsExactly(
                "GET /api/produits/2", "POST /api/commandes", "GET /api/commandes/101");
    }

    @Test
    void requeteInvalideRetourne400AvecDetailsSansLancerLeProcessus() {
        ReponseAppel reponse = poster(requete(2, "Ranim Koubaa", "email-invalide", 0));

        assertThat(reponse.status()).isEqualTo(400);
        JsonNode erreur = reponse.corps();
        assertThat(erreur.get("status").asInt()).isEqualTo(400);
        assertThat(erreur.get("path").asText()).isEqualTo("/api/orchestration/commandes");
        List<String> champs = new ArrayList<>();
        for (JsonNode detail : erreur.get("details")) {
            champs.add(detail.get("champ").asText());
        }
        assertThat(champs).containsExactly("email", "quantite");
        assertThat(StubUniShop.APPELS).isEmpty();
    }

    @Test
    void detailEtHistoriqueDesInstances() {
        ReponseAppel creation = poster(requete(2, "Ranim Koubaa", "ranim.koubaa@example.tn", 1));
        String identifiant = creation.corps().get("processInstanceId").asText();

        ResponseEntity<String> reponseDetail = restTemplate.getForEntity(
                "/api/orchestration/instances/" + identifiant, String.class);
        assertThat(reponseDetail.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode detail = lire(reponseDetail.getBody());
        assertThat(detail.get("resultat").get("statut").asText()).isEqualTo("CONFIRMEE");
        assertThat(detail.get("variables").get("commandeId").asInt()).isEqualTo(101);
        assertThat(detail.get("variables").get("commandeVerifiee").asBoolean()).isTrue();
        assertThat(detail.get("variables").get("stockRestant").asInt()).isEqualTo(37);
        assertThat(detail.get("variables").get("notification").asText()).contains("Confirmation envoyée");
        assertThat(detail.get("resultat").get("etapes")).isNotEmpty();

        ResponseEntity<String> reponseListe = restTemplate.getForEntity(
                "/api/orchestration/instances?limite=5", String.class);
        assertThat(reponseListe.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode instances = lire(reponseListe.getBody());
        assertThat(instances.isArray()).isTrue();
        JsonNode trouvee = null;
        for (JsonNode instance : instances) {
            if (identifiant.equals(instance.get("processInstanceId").asText())) {
                trouvee = instance;
            }
        }
        assertThat(trouvee).isNotNull();
        assertThat(trouvee.get("statut").asText()).isEqualTo("CONFIRMEE");
        assertThat(trouvee.get("nom").asText()).isEqualTo("Ranim Koubaa");
        assertThat(trouvee.get("commandeId").asInt()).isEqualTo(101);
    }

    @Test
    void instanceInconnueRetourne404() {
        ResponseEntity<String> reponse = restTemplate.getForEntity(
                "/api/orchestration/instances/instance-qui-nexiste-pas", String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        JsonNode erreur = lire(reponse.getBody());
        assertThat(erreur.get("status").asInt()).isEqualTo(404);
        assertThat(erreur.get("message").asText()).contains("Processus introuvable");
    }

    @Test
    void santeRefleteLaDisponibiliteDuServiceUniShop() {
        ResponseEntity<String> reponseOk = restTemplate.getForEntity("/api/orchestration/sante", String.class);
        assertThat(reponseOk.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode santeOk = lire(reponseOk.getBody());
        assertThat(santeOk.get("unishopDisponible").asBoolean()).isTrue();
        assertThat(santeOk.get("message").asText()).contains("disponible");
        assertThat(santeOk.get("latenceMs").asLong()).isGreaterThanOrEqualTo(0);

        StubUniShop.panneProduit = true;
        ResponseEntity<String> reponseKo = restTemplate.getForEntity("/api/orchestration/sante", String.class);
        assertThat(reponseKo.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode santeKo = lire(reponseKo.getBody());
        assertThat(santeKo.get("unishopDisponible").asBoolean()).isFalse();
        assertThat(santeKo.get("message").asText()).contains("HTTP 503");
    }

    @Test
    void consoleEtDocumentationOpenApiSontExposees() {
        ResponseEntity<String> console = restTemplate.getForEntity("/console.html", String.class);
        assertThat(console.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(console.getBody()).contains("UniShop · Orchestrateur SOA").contains("Démarrer le processus BPMN");

        ResponseEntity<String> apiDocs = restTemplate.getForEntity("/v3/api-docs", String.class);
        assertThat(apiDocs.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(apiDocs.getBody())
                .contains("/api/orchestration/commandes")
                .contains("/api/orchestration/instances")
                .contains("/api/orchestration/sante");
    }

    private Map<String, Object> requete(int produitId, String nom, String email, int quantite) {
        Map<String, Object> requete = new LinkedHashMap<>();
        requete.put("produitId", produitId);
        requete.put("nom", nom);
        requete.put("email", email);
        requete.put("quantite", quantite);
        return requete;
    }

    private ReponseAppel poster(Object requete) {
        HttpHeaders entetes = new HttpHeaders();
        entetes.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> reponse = restTemplate.postForEntity(
                "/api/orchestration/commandes", new HttpEntity<>(requete, entetes), String.class);
        return new ReponseAppel(reponse.getStatusCode().value(), lire(reponse.getBody()), reponse.getHeaders());
    }

    private JsonNode lire(String corps) {
        try {
            return objectMapper.readTree(corps);
        } catch (Exception ex) {
            throw new IllegalStateException("Corps JSON illisible : " + corps, ex);
        }
    }

    private static List<String> activites(JsonNode resultat) {
        List<String> activites = new ArrayList<>();
        for (JsonNode etape : resultat.get("etapes")) {
            activites.add(etape.get("activityId").asText());
        }
        return activites;
    }

    private record ReponseAppel(int status, JsonNode corps, HttpHeaders entetes) {
    }

    /**
     * Doublure HTTP de l'API UniShop. Les appels sont enregistrés dans l'ordre où le moteur BPMN les émet.
     */
    static final class StubUniShop {

        private static final ObjectMapper JSON = new ObjectMapper();
        private static final HttpServer SERVEUR;
        private static final Map<Integer, ProduitEtat> PRODUITS = new LinkedHashMap<>();
        private static final Map<Integer, String> COMMANDES = new LinkedHashMap<>();
        private static final AtomicInteger COMPTEUR_COMMANDES = new AtomicInteger(100);
        static final List<String> APPELS = Collections.synchronizedList(new ArrayList<>());
        static volatile boolean panneProduit;
        static volatile boolean panneCreation;
        static volatile boolean panneVerification;
        static volatile boolean conflitCreation;

        static {
            try {
                SERVEUR = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
                SERVEUR.createContext("/api/produits", StubUniShop::gererProduits);
                SERVEUR.createContext("/api/commandes", StubUniShop::gererCommandes);
                SERVEUR.setExecutor(Executors.newFixedThreadPool(4));
                SERVEUR.start();
            } catch (IOException ex) {
                throw new IllegalStateException("Impossible de démarrer le serveur UniShop de test", ex);
            }
        }

        private StubUniShop() {
        }

        static int port() {
            return SERVEUR.getAddress().getPort();
        }

        static synchronized void reinitialiser() {
            PRODUITS.clear();
            PRODUITS.put(1, new ProduitEtat(1, "Ordinateur portable", "Informatique", new BigDecimal("1899.00"), 12));
            PRODUITS.put(2, new ProduitEtat(2, "Souris sans fil", "Accessoires", new BigDecimal("49.90"), 38));
            COMMANDES.clear();
            APPELS.clear();
            COMPTEUR_COMMANDES.set(100);
            panneProduit = false;
            panneCreation = false;
            panneVerification = false;
            conflitCreation = false;
        }

        private static void gererProduits(HttpExchange echange) throws IOException {
            String methode = echange.getRequestMethod();
            String chemin = echange.getRequestURI().getPath();
            APPELS.add(methode + " " + chemin);
            if (!"GET".equals(methode)) {
                repondre(echange, 405, JSON.writeValueAsString(Map.of("message", "Méthode non autorisée.")));
                return;
            }
            if (panneProduit) {
                repondre(echange, 503, JSON.writeValueAsString(
                        Map.of("message", "La base de données est momentanément indisponible.")));
                return;
            }
            if ("/api/produits".equals(chemin)) {
                List<Map<String, Object>> liste = new ArrayList<>();
                synchronized (StubUniShop.class) {
                    for (ProduitEtat produit : PRODUITS.values()) {
                        liste.add(produitJson(produit));
                    }
                }
                repondre(echange, 200, JSON.writeValueAsString(liste));
                return;
            }
            if (chemin.startsWith("/api/produits/")) {
                int id = identifiant(chemin, "/api/produits/");
                if (id < 0) {
                    repondre(echange, 400, JSON.writeValueAsString(Map.of("message", "Identifiant invalide.")));
                    return;
                }
                String corps;
                synchronized (StubUniShop.class) {
                    ProduitEtat produit = PRODUITS.get(id);
                    if (produit == null) {
                        repondre(echange, 404, JSON.writeValueAsString(
                                Map.of("message", "Produit introuvable : id " + id + ".")));
                        return;
                    }
                    corps = JSON.writeValueAsString(produitJson(produit));
                }
                repondre(echange, 200, corps);
                return;
            }
            repondre(echange, 404, JSON.writeValueAsString(Map.of("message", "Ressource introuvable.")));
        }

        private static void gererCommandes(HttpExchange echange) throws IOException {
            String methode = echange.getRequestMethod();
            String chemin = echange.getRequestURI().getPath();
            APPELS.add(methode + " " + chemin);
            if ("POST".equals(methode) && "/api/commandes".equals(chemin)) {
                if (panneCreation) {
                    repondre(echange, 503, JSON.writeValueAsString(
                            Map.of("message", "La base de données est momentanément indisponible.")));
                    return;
                }
                String corps = new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                JsonNode requete = JSON.readTree(corps);
                int produitId = requete.get("produitId").asInt();
                int quantite = requete.get("quantite").asInt();
                String nom = requete.get("nom").asText();
                String email = requete.get("email").asText();
                synchronized (StubUniShop.class) {
                    ProduitEtat produit = PRODUITS.get(produitId);
                    if (produit == null) {
                        repondre(echange, 404, JSON.writeValueAsString(
                                Map.of("message", "Produit introuvable : id " + produitId + ".")));
                        return;
                    }
                    if (conflitCreation) {
                        repondre(echange, 409, JSON.writeValueAsString(Map.of("message",
                                "Stock insuffisant pour " + produit.nom + " : la dernière unité vient d'être réservée.")));
                        return;
                    }
                    if (produit.stock < quantite) {
                        repondre(echange, 409, JSON.writeValueAsString(Map.of("message",
                                "Stock insuffisant pour " + produit.nom + " : demandé " + quantite
                                        + ", stock disponible " + produit.stock + ".")));
                        return;
                    }
                    produit.stock -= quantite;
                    int id = COMPTEUR_COMMANDES.incrementAndGet();
                    BigDecimal total = produit.prix.multiply(BigDecimal.valueOf(quantite))
                            .setScale(2, RoundingMode.HALF_UP);

                    Map<String, Object> ligne = new LinkedHashMap<>();
                    ligne.put("produitId", produit.id);
                    ligne.put("nomProduit", produit.nom);
                    ligne.put("quantite", quantite);
                    ligne.put("prixUnitaire", produit.prix);
                    ligne.put("sousTotal", total);

                    Map<String, Object> commande = new LinkedHashMap<>();
                    commande.put("id", id);
                    commande.put("clientId", id);
                    commande.put("nomClient", nom);
                    commande.put("emailClient", email);
                    commande.put("dateCommande", "2026-12-18T02:30:00");
                    commande.put("statut", "EN_ATTENTE");
                    commande.put("montantTotal", total);
                    commande.put("lignes", List.of(ligne));

                    String json = JSON.writeValueAsString(commande);
                    COMMANDES.put(id, json);
                    echange.getResponseHeaders().add("Location", "/api/commandes/" + id);
                    repondre(echange, 201, json);
                }
                return;
            }
            if ("GET".equals(methode) && chemin.startsWith("/api/commandes/")) {
                if (panneVerification) {
                    repondre(echange, 503, JSON.writeValueAsString(
                            Map.of("message", "La base de données est momentanément indisponible.")));
                    return;
                }
                int id = identifiant(chemin, "/api/commandes/");
                if (id < 0) {
                    repondre(echange, 400, JSON.writeValueAsString(Map.of("message", "Identifiant invalide.")));
                    return;
                }
                String json;
                synchronized (StubUniShop.class) {
                    json = COMMANDES.get(id);
                }
                if (json == null) {
                    repondre(echange, 404, JSON.writeValueAsString(
                            Map.of("message", "Commande introuvable : id " + id + ".")));
                    return;
                }
                repondre(echange, 200, json);
                return;
            }
            repondre(echange, 405, JSON.writeValueAsString(Map.of("message", "Méthode non autorisée.")));
        }

        private static int identifiant(String chemin, String prefixe) {
            try {
                return Integer.parseInt(chemin.substring(prefixe.length()));
            } catch (NumberFormatException ex) {
                return -1;
            }
        }

        private static Map<String, Object> produitJson(ProduitEtat produit) {
            Map<String, Object> json = new LinkedHashMap<>();
            json.put("id", produit.id);
            json.put("nom", produit.nom);
            json.put("description", "Description de " + produit.nom + ".");
            json.put("prix", produit.prix);
            json.put("categorie", produit.categorie);
            json.put("stock", produit.stock);
            return json;
        }

        private static void repondre(HttpExchange echange, int status, String json) throws IOException {
            byte[] octets = json.getBytes(StandardCharsets.UTF_8);
            echange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            echange.sendResponseHeaders(status, octets.length);
            try (OutputStream flux = echange.getResponseBody()) {
                flux.write(octets);
            }
        }
    }

    private static final class ProduitEtat {
        final int id;
        final String nom;
        final String categorie;
        final BigDecimal prix;
        int stock;

        ProduitEtat(int id, String nom, String categorie, BigDecimal prix, int stock) {
            this.id = id;
            this.nom = nom;
            this.categorie = categorie;
            this.prix = prix;
            this.stock = stock;
        }
    }
}
