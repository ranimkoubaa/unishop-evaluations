package tn.unishop.commande;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Faux services produit et stock pour les tests d'intégration du service commande.
 * Les serveurs HTTP locaux enregistrent les appels reçus et simulent les réponses et les pannes.
 */
final class StubServices {

    static final ObjectMapper MAPPER = new ObjectMapper();

    final HttpServer serveurProduit;
    final HttpServer serveurStock;
    final int portProduit;
    final int portStock;

    final AtomicInteger appelsProduit = new AtomicInteger();
    final AtomicInteger appelsStock = new AtomicInteger();
    final AtomicInteger appelsSuppression = new AtomicInteger();
    final List<String> requetesProduit = new CopyOnWriteArrayList<>();
    final List<String> requetesStock = new CopyOnWriteArrayList<>();
    final List<String> corpsStock = new CopyOnWriteArrayList<>();

    final Map<Integer, Integer> stock = new ConcurrentHashMap<>();
    final Map<String, ReservationSimulee> reservations = new ConcurrentHashMap<>();

    volatile boolean panneProduit;
    volatile boolean panneStock;
    volatile boolean panneSuppression;

    static StubServices demarrer() {
        try {
            return new StubServices();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private StubServices() throws IOException {
        serveurProduit = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveurProduit.createContext("/api/produits/", this::traiterProduit);
        serveurProduit.createContext("/actuator/health", this::traiterSanteProduit);
        serveurProduit.setExecutor(Executors.newCachedThreadPool());
        serveurProduit.start();
        portProduit = serveurProduit.getAddress().getPort();

        serveurStock = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveurStock.createContext("/api/stocks/", this::traiterStock);
        serveurStock.createContext("/actuator/health", this::traiterSanteStock);
        serveurStock.setExecutor(Executors.newCachedThreadPool());
        serveurStock.start();
        portStock = serveurStock.getAddress().getPort();

        reinitialiser();
    }

    void reinitialiser() {
        appelsProduit.set(0);
        appelsStock.set(0);
        appelsSuppression.set(0);
        requetesProduit.clear();
        requetesStock.clear();
        corpsStock.clear();
        reservations.clear();
        panneProduit = false;
        panneStock = false;
        panneSuppression = false;
        stock.put(1, 12);
        stock.put(2, 40);
        stock.put(3, 25);
        stock.put(4, 18);
    }

    String urlProduit() {
        return "http://127.0.0.1:" + portProduit;
    }

    String urlStock() {
        return "http://127.0.0.1:" + portStock;
    }

    private void traiterProduit(HttpExchange exchange) throws IOException {
        String chemin = exchange.getRequestURI().getPath();
        requetesProduit.add(exchange.getRequestMethod() + " " + chemin);
        appelsProduit.incrementAndGet();
        if (panneProduit) {
            repondre(exchange, 503, "{\"message\":\"Panne simulée du service produit.\"}");
            return;
        }
        String identifiant = chemin.substring(chemin.lastIndexOf('/') + 1);
        try {
            int id = Integer.parseInt(identifiant);
            switch (id) {
                case 1 -> repondre(exchange, 200, produitJson(1, "Ordinateur portable", "1899.00", "Informatique"));
                case 2 -> repondre(exchange, 200, produitJson(2, "Souris sans fil", "49.90", "Accessoires"));
                case 3 -> repondre(exchange, 200, produitJson(3, "Clavier USB", "69.00", "Accessoires"));
                case 4 -> repondre(exchange, 200, produitJson(4, "Casque audio", "119.50", "Audio"));
                default -> repondre(exchange, 404, "{\"message\":\"Produit introuvable : id " + id + ".\"}");
            }
        } catch (NumberFormatException ex) {
            repondre(exchange, 404, "{\"message\":\"Produit introuvable.\"}");
        }
    }

    private String produitJson(int id, String nom, String prix, String categorie) {
        return "{\"id\":" + id + ",\"nom\":\"" + nom + "\",\"description\":\"Produit de test\",\"prix\":" + prix
                + ",\"categorie\":\"" + categorie + "\"}";
    }

    private void traiterSanteProduit(HttpExchange exchange) throws IOException {
        repondre(exchange, 200, "{\"status\":\"UP\"}");
    }

    private void traiterStock(HttpExchange exchange) throws IOException {
        String methode = exchange.getRequestMethod();
        String chemin = exchange.getRequestURI().getPath();
        requetesStock.add(methode + " " + chemin);
        if ("POST".equals(methode) && "/api/stocks/reservations".equals(chemin)) {
            appelsStock.incrementAndGet();
            String corps = lireCorps(exchange);
            corpsStock.add(corps);
            if (panneStock) {
                repondre(exchange, 503, "{\"message\":\"Panne simulée du service stock.\"}");
                return;
            }
            JsonNode json = MAPPER.readTree(corps);
            String reference = json.path("reference").asText();
            int produitId = json.path("produitId").asInt();
            int quantite = json.path("quantite").asInt();
            ReservationSimulee existante = reservations.get(reference);
            if (existante != null) {
                int restant = stock.getOrDefault(produitId, 0);
                repondre(exchange, 200, "{\"reference\":\"" + reference + "\",\"produitId\":" + produitId
                        + ",\"quantite\":" + existante.quantite() + ",\"quantiteRestante\":" + restant
                        + ",\"statut\":\"RESERVEE\"}");
                return;
            }
            if (!stock.containsKey(produitId)) {
                repondre(exchange, 404, "{\"message\":\"Stock introuvable pour le produit : id " + produitId + ".\"}");
                return;
            }
            int disponible = stock.get(produitId);
            if (disponible < quantite) {
                repondre(exchange, 409, "{\"message\":\"Stock insuffisant pour le produit " + produitId + " : "
                        + quantite + " demandé(s), " + disponible + " disponible(s).\",\"details\":{\"produitId\":\""
                        + produitId + "\",\"quantiteDemandee\":\"" + quantite + "\",\"quantiteDisponible\":\""
                        + disponible + "\"}}");
                return;
            }
            stock.put(produitId, disponible - quantite);
            reservations.put(reference, new ReservationSimulee(produitId, quantite));
            repondre(exchange, 201, "{\"reference\":\"" + reference + "\",\"produitId\":" + produitId
                    + ",\"quantite\":" + quantite + ",\"quantiteRestante\":" + (disponible - quantite)
                    + ",\"statut\":\"RESERVEE\"}");
            return;
        }
        if ("DELETE".equals(methode) && chemin.startsWith("/api/stocks/reservations/")) {
            appelsSuppression.incrementAndGet();
            String reference = chemin.substring("/api/stocks/reservations/".length());
            if (panneSuppression) {
                repondre(exchange, 503, "{\"message\":\"Panne simulée du service stock.\"}");
                return;
            }
            ReservationSimulee reservation = reservations.remove(reference);
            if (reservation == null) {
                repondre(exchange, 404, "{\"message\":\"Réservation introuvable : référence " + reference + ".\"}");
                return;
            }
            int restant = stock.merge(reservation.produitId(), reservation.quantite(), Integer::sum);
            repondre(exchange, 200, "{\"reference\":\"" + reference + "\",\"produitId\":" + reservation.produitId()
                    + ",\"quantite\":" + reservation.quantite() + ",\"quantiteRestante\":" + restant
                    + ",\"statut\":\"LIBEREE\"}");
            return;
        }
        repondre(exchange, 404, "{\"message\":\"Route inconnue dans le stub stock.\"}");
    }

    private void traiterSanteStock(HttpExchange exchange) throws IOException {
        if (panneStock) {
            repondre(exchange, 503, "{\"status\":\"DOWN\"}");
        } else {
            repondre(exchange, 200, "{\"status\":\"UP\"}");
        }
    }

    private static String lireCorps(HttpExchange exchange) throws IOException {
        try (InputStream entree = exchange.getRequestBody()) {
            return new String(entree.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void repondre(HttpExchange exchange, int statut, String json) throws IOException {
        byte[] octets = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statut, octets.length);
        try (OutputStream sortie = exchange.getResponseBody()) {
            sortie.write(octets);
        }
    }

    record ReservationSimulee(int produitId, int quantite) {
    }
}
