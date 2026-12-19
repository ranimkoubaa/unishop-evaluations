package tn.unishop.commande.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tn.unishop.commande.exception.ProduitIntrouvableException;
import tn.unishop.commande.exception.ServiceIndisponibleException;

@Component
public class ProduitClient {

    private static final Logger log = LoggerFactory.getLogger(ProduitClient.class);

    private final RestClient restClient;

    public ProduitClient(@Qualifier("produitRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public ProduitApi trouver(int produitId) {
        log.info("Appel du service produit : GET /api/produits/{}", produitId);
        try {
            ProduitApi produit = restClient.get()
                    .uri("/api/produits/{id}", produitId)
                    .retrieve()
                    .body(ProduitApi.class);
            if (produit == null) {
                throw new ServiceIndisponibleException("produit-service",
                        "Le service produit a renvoyé une réponse vide.", null);
            }
            log.info("Produit reçu : {} '{}', prix {} TND", produit.id(), produit.nom(), produit.prix());
            return produit;
        } catch (RestClientResponseException ex) {
            int statut = ex.getStatusCode().value();
            log.warn("Le service produit a répondu HTTP {} pour le produit {}", statut, produitId);
            if (statut == 404) {
                throw new ProduitIntrouvableException(produitId);
            }
            throw new ServiceIndisponibleException("produit-service",
                    "Le service produit a répondu en erreur (HTTP " + statut + ").", null);
        } catch (ResourceAccessException ex) {
            String cause = ex.getMostSpecificCause().getMessage();
            log.warn("Le service produit est injoignable : {}", cause);
            throw new ServiceIndisponibleException("produit-service",
                    "Le service produit est injoignable (" + cause + ").", null);
        }
    }
}
