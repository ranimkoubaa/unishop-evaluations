package tn.unishop.stock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class StockIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void reinitialiserLesDonnees() {
        jdbcTemplate.update("DELETE FROM reservation");
        jdbcTemplate.update("UPDATE stock SET quantite = 12 WHERE produit_id = 1");
        jdbcTemplate.update("UPDATE stock SET quantite = 40 WHERE produit_id = 2");
        jdbcTemplate.update("UPDATE stock SET quantite = 25 WHERE produit_id = 3");
        jdbcTemplate.update("UPDATE stock SET quantite = 18 WHERE produit_id = 4");
    }

    @Test
    void leStockEstExpose() {
        ResponseEntity<String> liste = restTemplate.getForEntity("/api/stocks", String.class);
        assertThat(liste.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(liste.getBody()).contains("\"produitId\":1").contains("\"produitId\":4");

        ResponseEntity<String> detail = restTemplate.getForEntity("/api/stocks/2", String.class);
        assertThat(detail.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(detail.getBody()).contains("\"produitId\":2").contains("\"quantite\":40");
    }

    @Test
    void uneReservationDecrementeLeStock() {
        ResponseEntity<String> reponse = restTemplate.postForEntity(
                "/api/stocks/reservations",
                Map.of("reference", "RES-1", "produitId", 2, "quantite", 3),
                String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(reponse.getBody())
                .contains("\"reference\":\"RES-1\"")
                .contains("\"quantiteRestante\":37")
                .contains("\"statut\":\"RESERVEE\"");
        assertThat(restTemplate.getForObject("/api/stocks/2", String.class)).contains("\"quantite\":37");
    }

    @Test
    void laMemeReferenceEstIdempotente() {
        Map<String, Object> requete = Map.of("reference", "RES-IDEM", "produitId", 2, "quantite", 3);

        ResponseEntity<String> premiere = restTemplate.postForEntity("/api/stocks/reservations", requete, String.class);
        ResponseEntity<String> seconde = restTemplate.postForEntity("/api/stocks/reservations", requete, String.class);

        assertThat(premiere.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(seconde.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(seconde.getBody()).contains("\"quantiteRestante\":37");
        assertThat(restTemplate.getForObject("/api/stocks/2", String.class)).contains("\"quantite\":37");
    }

    @Test
    void leStockInsuffisantEstRefuse() {
        ResponseEntity<String> reponse = restTemplate.postForEntity(
                "/api/stocks/reservations",
                Map.of("reference", "RES-KO", "produitId", 1, "quantite", 999),
                String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(reponse.getBody())
                .contains("Stock insuffisant pour le produit 1")
                .contains("\"quantiteDisponible\":\"12\"");
        assertThat(restTemplate.getForObject("/api/stocks/1", String.class)).contains("\"quantite\":12");
    }

    @Test
    void laLiberationCompenseLaReservation() {
        restTemplate.postForEntity(
                "/api/stocks/reservations",
                Map.of("reference", "RES-COMP", "produitId", 2, "quantite", 5),
                String.class);

        ResponseEntity<String> liberation = restTemplate.exchange(
                "/api/stocks/reservations/RES-COMP",
                org.springframework.http.HttpMethod.DELETE,
                null,
                String.class);

        assertThat(liberation.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(liberation.getBody())
                .contains("\"statut\":\"LIBEREE\"")
                .contains("\"quantiteRestante\":40");
        assertThat(restTemplate.getForObject("/api/stocks/2", String.class)).contains("\"quantite\":40");

        ResponseEntity<String> secondeLiberation = restTemplate.exchange(
                "/api/stocks/reservations/RES-COMP",
                org.springframework.http.HttpMethod.DELETE,
                null,
                String.class);
        assertThat(secondeLiberation.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(restTemplate.getForObject("/api/stocks/2", String.class)).contains("\"quantite\":40");
    }

    @Test
    void leProduitInconnuRetourne404() {
        ResponseEntity<String> stock = restTemplate.getForEntity("/api/stocks/99", String.class);
        assertThat(stock.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(stock.getBody()).contains("Stock introuvable pour le produit : id 99.");

        ResponseEntity<String> reservation = restTemplate.postForEntity(
                "/api/stocks/reservations",
                Map.of("reference", "RES-404", "produitId", 99, "quantite", 1),
                String.class);
        assertThat(reservation.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void lesRequetesInvalidesRetournent400() {
        ResponseEntity<String> reponse = restTemplate.postForEntity(
                "/api/stocks/reservations",
                Map.of("reference", "x", "produitId", 2, "quantite", 0),
                String.class);

        assertThat(reponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(reponse.getBody())
                .contains("\"reference\"")
                .contains("\"quantite\"")
                .contains("Un ou plusieurs champs sont invalides.");
    }

    @Test
    void lesReservationsConcurrentesRespectentLeStock() throws Exception {
        int nombreRequetes = 25;
        int stockInitial = 18;
        ExecutorService executeur = Executors.newFixedThreadPool(10);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<Integer>> resultats = new ArrayList<>();

        for (int i = 0; i < nombreRequetes; i++) {
            final int index = i;
            resultats.add(executeur.submit(() -> {
                depart.await();
                ResponseEntity<String> reponse = restTemplate.postForEntity(
                        "/api/stocks/reservations",
                        Map.of("reference", "CONC-" + index, "produitId", 4, "quantite", 1),
                        String.class);
                return reponse.getStatusCode().value();
            }));
        }

        depart.countDown();
        List<Integer> statuts = new ArrayList<>();
        for (Future<Integer> resultat : resultats) {
            statuts.add(resultat.get(30, TimeUnit.SECONDS));
        }
        executeur.shutdown();

        long creees = statuts.stream().filter(statut -> statut == 201).count();
        long refusees = statuts.stream().filter(statut -> statut == 409).count();
        assertThat(creees).isEqualTo(stockInitial);
        assertThat(refusees).isEqualTo(nombreRequetes - stockInitial);
        assertThat(restTemplate.getForObject("/api/stocks/4", String.class)).contains("\"quantite\":0");
    }
}
