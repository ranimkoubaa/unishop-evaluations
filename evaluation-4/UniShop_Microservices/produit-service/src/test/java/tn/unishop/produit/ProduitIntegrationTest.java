package tn.unishop.produit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ProduitIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void leCatalogueEstExpose() {
        ResponseEntity<String> reponse = restTemplate.getForEntity("/api/produits", String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reponse.getBody())
                .contains("Ordinateur portable")
                .contains("Souris sans fil")
                .contains("Clavier USB")
                .contains("Casque audio");
    }

    @Test
    void laRechercheFiltreParMotCle() {
        ResponseEntity<String> reponse = restTemplate.getForEntity("/api/produits?terme=souris", String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reponse.getBody()).contains("Souris sans fil");
        assertThat(reponse.getBody()).doesNotContain("Clavier USB");
    }

    @Test
    void leDetailInconnuRetourne404() {
        ResponseEntity<String> reponse = restTemplate.getForEntity("/api/produits/99", String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(reponse.getBody()).contains("Produit introuvable : id 99.");
    }

    @Test
    void laSanteEstDisponible() {
        ResponseEntity<String> reponse = restTemplate.getForEntity("/actuator/health", String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reponse.getBody()).contains("\"status\":\"UP\"");
    }
}
