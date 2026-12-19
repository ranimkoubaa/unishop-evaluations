package tn.unishop.commande.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tn.unishop.commande.exception.ProduitIntrouvableException;
import tn.unishop.commande.exception.ServiceIndisponibleException;
import tn.unishop.commande.exception.StockInsuffisantException;

@Component
public class StockClient {

    private static final Logger log = LoggerFactory.getLogger(StockClient.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public StockClient(@Qualifier("stockRestClient") RestClient restClient, ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    public ReservationApi reserver(String reference, int produitId, int quantite) {
        log.info("Appel du service stock : POST /api/stocks/reservations (référence {}, produit {}, quantité {})",
                reference, produitId, quantite);
        try {
            ReservationApi reservation = restClient.post()
                    .uri("/api/stocks/reservations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ReservationRequestApi(reference, produitId, quantite))
                    .retrieve()
                    .body(ReservationApi.class);
            if (reservation == null) {
                throw new ServiceIndisponibleException("stock-service",
                        "Le service stock a renvoyé une réponse vide.", null);
            }
            log.info("Réservation {} acceptée, stock restant : {}", reservation.reference(), reservation.quantiteRestante());
            return reservation;
        } catch (RestClientResponseException ex) {
            int statut = ex.getStatusCode().value();
            JsonNode corps = lireJson(ex.getResponseBodyAsString());
            log.warn("Le service stock a répondu HTTP {} pour la réservation {}", statut, reference);
            if (statut == 409) {
                JsonNode details = corps.path("details");
                Integer disponible = details.has("quantiteDisponible")
                        ? details.path("quantiteDisponible").asInt()
                        : null;
                throw new StockInsuffisantException(produitId, quantite, disponible, null);
            }
            if (statut == 404) {
                throw new ProduitIntrouvableException("Produit introuvable dans le service de stock : id " + produitId + ".");
            }
            throw new ServiceIndisponibleException("stock-service",
                    "Le service stock a répondu en erreur (HTTP " + statut + ").", null);
        } catch (ResourceAccessException ex) {
            String cause = ex.getMostSpecificCause().getMessage();
            log.warn("Le service stock est injoignable : {}", cause);
            throw new ServiceIndisponibleException("stock-service",
                    "Le service stock est injoignable (" + cause + ").", null);
        }
    }

    /**
     * Action de compensation : libère une réservation déjà acceptée par le service stock.
     * Retourne true si la libération a abouti, false sinon (le détail est journalisé).
     */
    public boolean liberer(String reference) {
        log.info("Compensation : DELETE /api/stocks/reservations/{}", reference);
        try {
            restClient.delete()
                    .uri("/api/stocks/reservations/{reference}", reference)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Réservation {} libérée avec succès.", reference);
            return true;
        } catch (RestClientResponseException ex) {
            log.warn("La libération de la réservation {} a échoué : HTTP {}", reference, ex.getStatusCode().value());
            return false;
        } catch (ResourceAccessException ex) {
            log.warn("La libération de la réservation {} a échoué : service stock injoignable.", reference);
            return false;
        }
    }

    private JsonNode lireJson(String corps) {
        try {
            return corps == null || corps.isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(corps);
        } catch (Exception ex) {
            return objectMapper.createObjectNode();
        }
    }
}
