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

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:commande_compensation;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
                "unishop.commande.simuler-echec-confirmation=true"
        })
@ActiveProfiles("test")
class CommandeCompensationIntegrationTest {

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

    @Test
    void unEchecDeConfirmationLibereLaReservationDeStock() throws Exception {
        HttpHeaders entetes = new HttpHeaders();
        entetes.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> corps = Map.of(
                "produitId", 2,
                "nom", "Ranim Koubaa",
                "email", "ranim.koubaa@example.tn",
                "quantite", 1);

        ResponseEntity<String> reponse = restTemplate.postForEntity(
                "/api/commandes", new HttpEntity<>(corps, entetes), String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        JsonNode erreur = MAPPER.readTree(reponse.getBody());
        assertThat(erreur.path("message").asText()).contains("libérée");
        assertThat(erreur.path("details").path("commandeId").asText()).isEqualTo("1");

        assertThat(STUB.appelsStock.get()).isEqualTo(1);
        assertThat(STUB.appelsSuppression.get()).isEqualTo(1);
        assertThat(STUB.stock.get(2)).isEqualTo(40);

        JsonNode commandes = MAPPER.readTree(restTemplate.getForObject("/api/commandes", String.class));
        assertThat(commandes).hasSize(1);
        assertThat(commandes.get(0).path("statut").asText()).isEqualTo("ANNULEE");
        assertThat(commandes.get(0).path("motif").asText()).isEqualTo("ECHEC_CONFIRMATION");
        assertThat(commandes.get(0).has("reservationRef")).isFalse();
    }
}
