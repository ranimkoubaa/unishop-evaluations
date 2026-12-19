package tn.unishop.commande;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CommandeIntegrationTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final StubServices STUB = StubServices.demarrer();

    @DynamicPropertySource
    static void proprietes(DynamicPropertyRegistry registry) {
        registry.add("unishop.services.produit-url", STUB::urlProduit);
        registry.add("unishop.services.stock-url", STUB::urlStock);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void reinitialiser() {
        jdbcTemplate.update("DELETE FROM ligne_commande");
        jdbcTemplate.update("DELETE FROM commande");
        jdbcTemplate.update("DELETE FROM client");
        jdbcTemplate.execute("ALTER TABLE commande ALTER COLUMN id RESTART WITH 1");
        jdbcTemplate.execute("ALTER TABLE client ALTER COLUMN id RESTART WITH 1");
        STUB.reinitialiser();
    }

    private ResponseEntity<String> posterCommande(int produitId, String nom, String email, int quantite) {
        HttpHeaders entetes = new HttpHeaders();
        entetes.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> corps = Map.of(
                "produitId", produitId,
                "nom", nom,
                "email", email,
                "quantite", quantite);
        return restTemplate.postForEntity("/api/commandes", new HttpEntity<>(corps, entetes), String.class);
    }

    private JsonNode json(String corps) throws Exception {
        return MAPPER.readTree(corps);
    }

    @Test
    void commandeNominaleConfirmeeEtStockReserve() throws Exception {
        ResponseEntity<String> reponse = posterCommande(2, "Ranim Koubaa", "ranim.koubaa@example.tn", 2);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode commande = json(reponse.getBody());
        assertThat(commande.path("id").asInt()).isEqualTo(1);
        assertThat(commande.path("statut").asText()).isEqualTo("CONFIRMEE");
        assertThat(commande.path("nomClient").asText()).isEqualTo("Ranim Koubaa");
        assertThat(new BigDecimal(commande.path("montantTotal").asText())).isEqualByComparingTo("99.80");
        assertThat(commande.path("reservationRef").asText()).isEqualTo("CMD-1");
        JsonNode ligne = commande.path("lignes").get(0);
        assertThat(ligne.path("produitId").asInt()).isEqualTo(2);
        assertThat(ligne.path("nomProduit").asText()).isEqualTo("Souris sans fil");
        assertThat(ligne.path("quantite").asInt()).isEqualTo(2);
        assertThat(new BigDecimal(ligne.path("prixUnitaire").asText())).isEqualByComparingTo("49.90");
        assertThat(new BigDecimal(ligne.path("sousTotal").asText())).isEqualByComparingTo("99.80");

        assertThat(STUB.appelsProduit.get()).isEqualTo(1);
        assertThat(STUB.appelsStock.get()).isEqualTo(1);
        assertThat(STUB.stock.get(2)).isEqualTo(38);
        assertThat(STUB.corpsStock.get(0)).contains("CMD-1").contains("\"produitId\":2").contains("\"quantite\":2");

        ResponseEntity<String> detail = restTemplate.getForEntity("/api/commandes/1", String.class);
        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(json(detail.getBody()).path("statut").asText()).isEqualTo("CONFIRMEE");
    }

    @Test
    void produitIntrouvableRetourne404SansCommande() throws Exception {
        ResponseEntity<String> reponse = posterCommande(99, "Ranim Koubaa", "ranim.koubaa@example.tn", 1);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(json(reponse.getBody()).path("message").asText()).contains("Produit introuvable : id 99.");
        assertThat(STUB.appelsProduit.get()).isEqualTo(1);
        assertThat(STUB.appelsStock.get()).isZero();
        assertThat(restTemplate.getForObject("/api/commandes", String.class)).isEqualTo("[]");
    }

    @Test
    void stockInsuffisantRetourne409EtCommandeRefusee() throws Exception {
        ResponseEntity<String> reponse = posterCommande(1, "Amélie Élève", "amelie.eleve@example.tn", 999);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        JsonNode erreur = json(reponse.getBody());
        assertThat(erreur.path("message").asText()).contains("Stock insuffisant pour le produit 1");
        assertThat(erreur.path("details").path("commandeId").asText()).isEqualTo("1");
        assertThat(erreur.path("details").path("quantiteDisponible").asText()).isEqualTo("12");

        JsonNode commandes = json(restTemplate.getForObject("/api/commandes", String.class));
        assertThat(commandes).hasSize(1);
        assertThat(commandes.get(0).path("statut").asText()).isEqualTo("REFUSEE");
        assertThat(commandes.get(0).path("motif").asText()).isEqualTo("STOCK_INSUFFISANT");
        assertThat(commandes.get(0).has("reservationRef")).isFalse();
        assertThat(STUB.stock.get(1)).isEqualTo(12);
    }

    @Test
    void panneProduitRetourne503SansCommande() throws Exception {
        STUB.panneProduit = true;

        ResponseEntity<String> reponse = posterCommande(2, "Ranim Koubaa", "ranim.koubaa@example.tn", 1);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        JsonNode erreur = json(reponse.getBody());
        assertThat(erreur.path("details").path("service").asText()).isEqualTo("produit-service");
        assertThat(erreur.path("details").has("commandeId")).isFalse();
        assertThat(STUB.appelsStock.get()).isZero();
        assertThat(restTemplate.getForObject("/api/commandes", String.class)).isEqualTo("[]");
    }

    @Test
    void panneStockRetourne503EtCommandeAnnulee() throws Exception {
        STUB.panneStock = true;

        ResponseEntity<String> reponse = posterCommande(2, "Ranim Koubaa", "ranim.koubaa@example.tn", 1);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        JsonNode erreur = json(reponse.getBody());
        assertThat(erreur.path("details").path("service").asText()).isEqualTo("stock-service");
        assertThat(erreur.path("details").path("commandeId").asText()).isEqualTo("1");

        JsonNode commandes = json(restTemplate.getForObject("/api/commandes", String.class));
        assertThat(commandes).hasSize(1);
        assertThat(commandes.get(0).path("statut").asText()).isEqualTo("ANNULEE");
        assertThat(commandes.get(0).path("motif").asText()).isEqualTo("SERVICE_INDISPONIBLE");
        assertThat(STUB.appelsSuppression.get()).isZero();
        assertThat(STUB.stock.get(2)).isEqualTo(40);
    }

    @Test
    void requeteInvalideRetourne400SansAppel() throws Exception {
        ResponseEntity<String> reponse = posterCommande(2, "Ranim Koubaa", "adresse-invalide", 0);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode erreur = json(reponse.getBody());
        assertThat(erreur.path("message").asText()).isEqualTo("Un ou plusieurs champs sont invalides.");
        assertThat(erreur.path("details").has("email")).isTrue();
        assertThat(erreur.path("details").has("quantite")).isTrue();
        assertThat(STUB.appelsProduit.get()).isZero();
        assertThat(STUB.appelsStock.get()).isZero();
        assertThat(restTemplate.getForObject("/api/commandes", String.class)).isEqualTo("[]");
    }

    @Test
    void commandeInconnueRetourne404() {
        ResponseEntity<String> reponse = restTemplate.getForEntity("/api/commandes/999", String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(reponse.getBody()).contains("Commande introuvable : id 999.");
    }

    @Test
    void laSanteEstDisponible() {
        ResponseEntity<String> reponse = restTemplate.getForEntity("/actuator/health", String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reponse.getBody()).contains("\"status\":\"UP\"");
    }
}
