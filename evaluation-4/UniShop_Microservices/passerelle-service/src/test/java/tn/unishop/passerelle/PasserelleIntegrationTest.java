package tn.unishop.passerelle;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PasserelleIntegrationTest {

    private static final StubPasserelle PRODUIT = StubPasserelle.demarrer("produit");
    private static final StubPasserelle STOCK = StubPasserelle.demarrer("stock");
    private static final StubPasserelle COMMANDE = StubPasserelle.demarrer("commande");

    @DynamicPropertySource
    static void proprietes(DynamicPropertyRegistry registry) {
        registry.add("unishop.services.produit-url", PRODUIT::url);
        registry.add("unishop.services.stock-url", STOCK::url);
        registry.add("unishop.services.commande-url", COMMANDE::url);
    }

    @LocalServerPort
    private int port;

    private WebTestClient client;

    @BeforeEach
    void preparerClient() {
        client = WebTestClient.bindToServer()
                .baseUrl("http://127.0.0.1:" + port)
                .build();
        COMMANDE.dernierCorps.set("");
    }

    @Test
    void lesRoutesProduitEtStockSontRelayees() {
        client.get().uri("/api/produits/2").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.nom").isEqualTo("Souris sans fil")
                .jsonPath("$.prix").isEqualTo(49.90);

        client.get().uri("/api/stocks/2").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.produitId").isEqualTo(2)
                .jsonPath("$.quantite").isEqualTo(40);
    }

    @Test
    void laCreationDeCommandeEstRelayeeAvecSonCorps() {
        client.post().uri("/api/commandes")
                .header("Content-Type", "application/json")
                .bodyValue("""
                        {"produitId":2,"nom":"Ranim Koubaa","email":"ranim.koubaa@example.tn","quantite":1}
                        """)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.statut").isEqualTo("CONFIRMEE");

        org.assertj.core.api.Assertions.assertThat(COMMANDE.dernierCorps.get())
                .contains("\"produitId\":2")
                .contains("Ranim Koubaa");
    }

    @Test
    void lEtatDesServicesEstAgrege() {
        client.get().uri("/api/passerelle/services").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.passerelle.statut").isEqualTo("UP")
                .jsonPath("$.services.length()").isEqualTo(3)
                .jsonPath("$.services[0].nom").isEqualTo("produit-service")
                .jsonPath("$.services[0].statut").isEqualTo("UP")
                .jsonPath("$.services[1].nom").isEqualTo("stock-service")
                .jsonPath("$.services[1].statut").isEqualTo("UP")
                .jsonPath("$.services[2].nom").isEqualTo("commande-service")
                .jsonPath("$.services[2].statut").isEqualTo("DOWN");
    }

    @Test
    void laConsoleEstServie() {
        client.get().uri("/").exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith("text/html")
                .expectBody(String.class)
                .value(corps -> org.assertj.core.api.Assertions.assertThat(corps)
                        .contains("UniShop Microservices")
                        .contains("Nouvelle commande"));
    }

    @Test
    void uneRouteInconnueRetourne404() {
        client.get().uri("/api/inconnu").exchange()
                .expectStatus().isNotFound();
    }

    static final class StubPasserelle {

        private final HttpServer serveur;
        private final int port;
        private final String type;
        final AtomicReference<String> dernierCorps = new AtomicReference<>("");

        static StubPasserelle demarrer(String type) {
            try {
                return new StubPasserelle(type);
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }

        private StubPasserelle(String type) throws IOException {
            this.type = type;
            this.serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            this.serveur.createContext("/", this::traiter);
            this.serveur.setExecutor(Executors.newCachedThreadPool());
            this.serveur.start();
            this.port = serveur.getAddress().getPort();
        }

        String url() {
            return "http://127.0.0.1:" + port;
        }

        private void traiter(HttpExchange exchange) throws IOException {
            String chemin = exchange.getRequestURI().getPath();
            String methode = exchange.getRequestMethod();
            if ("/actuator/health".equals(chemin)) {
                if ("commande".equals(type)) {
                    repondre(exchange, 503, "{\"status\":\"DOWN\"}");
                } else {
                    repondre(exchange, 200, "{\"status\":\"UP\",\"components\":{\"db\":{\"status\":\"UP\"}}}");
                }
                return;
            }
            if ("produit".equals(type) && "GET".equals(methode) && "/api/produits/2".equals(chemin)) {
                repondre(exchange, 200, "{\"id\":2,\"nom\":\"Souris sans fil\",\"description\":\"Souris\",\"prix\":49.90,\"categorie\":\"Accessoires\"}");
                return;
            }
            if ("stock".equals(type) && "GET".equals(methode) && "/api/stocks/2".equals(chemin)) {
                repondre(exchange, 200, "{\"produitId\":2,\"quantite\":40}");
                return;
            }
            if ("commande".equals(type) && "POST".equals(methode) && "/api/commandes".equals(chemin)) {
                String corps = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                dernierCorps.set(corps);
                repondre(exchange, 201, "{\"id\":1,\"statut\":\"CONFIRMEE\",\"montantTotal\":49.90}");
                return;
            }
            repondre(exchange, 404, "{\"message\":\"Route inconnue dans le stub " + type + ".\"}");
        }

        private static void repondre(HttpExchange exchange, int statut, String json) throws IOException {
            byte[] octets = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(statut, octets.length);
            try (OutputStream sortie = exchange.getResponseBody()) {
                sortie.write(octets);
            }
        }
    }
}
