package tn.unishop.orchestrateur.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tn.unishop.orchestrateur.client.dto.CommandeApi;
import tn.unishop.orchestrateur.client.dto.CommandeRequeteApi;
import tn.unishop.orchestrateur.client.dto.DisponibiliteApi;
import tn.unishop.orchestrateur.client.dto.ProduitApi;
import tn.unishop.orchestrateur.client.exception.CommandeIntrouvableException;
import tn.unishop.orchestrateur.client.exception.ProduitIntrouvableException;
import tn.unishop.orchestrateur.client.exception.RequeteRefuseeException;
import tn.unishop.orchestrateur.client.exception.ServiceIndisponibleException;
import tn.unishop.orchestrateur.client.exception.StockInsuffisantException;

import java.nio.charset.StandardCharsets;

/**
 * Adaptateur HTTP vers les services Web REST exposés par UniShop (Évaluation 2).
 * Toute la médiation technique (URL, JSON, codes HTTP, délais) est centralisée ici :
 * les délégués BPMN ne manipulent que des objets métier et des exceptions explicites.
 */
@Component
public class UniShopClient {

    private static final Logger log = LoggerFactory.getLogger(UniShopClient.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public UniShopClient(RestClient uniShopRestClient, ObjectMapper objectMapper) {
        this.restClient = uniShopRestClient;
        this.objectMapper = objectMapper;
    }

    public ProduitApi trouverProduit(int produitId) {
        log.info("Appel du service Web UniShop : GET /api/produits/{}", produitId);
        try {
            ProduitApi produit = restClient.get()
                    .uri("/api/produits/{id}", produitId)
                    .retrieve()
                    .body(ProduitApi.class);
            if (produit == null) {
                throw new ServiceIndisponibleException("Le service UniShop a renvoyé une réponse vide pour le produit " + produitId + ".");
            }
            log.info("Réponse UniShop : produit {} '{}', prix {} TND, stock {}",
                    produit.id(), produit.nom(), produit.prix(), produit.stock());
            return produit;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            String message = extraireMessage(ex);
            log.warn("Le service Web UniShop a répondu {} sur GET /api/produits/{} : {}", status, produitId, message);
            if (status == 404) {
                throw new ProduitIntrouvableException(message);
            }
            if (status == 400) {
                throw new RequeteRefuseeException(message);
            }
            throw new ServiceIndisponibleException(
                    "Le service UniShop a répondu en erreur (HTTP " + status + ") : " + message);
        } catch (ResourceAccessException ex) {
            throw serviceInjoignable(ex);
        }
    }

    public CommandeApi creerCommande(CommandeRequeteApi requete) {
        log.info("Appel du service Web UniShop : POST /api/commandes (produit {}, quantité {})",
                requete.produitId(), requete.quantite());
        try {
            CommandeApi commande = restClient.post()
                    .uri("/api/commandes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requete)
                    .retrieve()
                    .body(CommandeApi.class);
            if (commande == null) {
                throw new ServiceIndisponibleException("Le service UniShop a renvoyé une réponse vide lors de la création de la commande.");
            }
            log.info("Réponse UniShop : commande n°{} créée, statut {}, montant {} TND",
                    commande.id(), commande.statut(), commande.montantTotal());
            return commande;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            String message = extraireMessage(ex);
            log.warn("Le service Web UniShop a répondu {} sur POST /api/commandes : {}", status, message);
            if (status == 404) {
                throw new ProduitIntrouvableException(message);
            }
            if (status == 409) {
                throw new StockInsuffisantException(message);
            }
            if (status == 400) {
                throw new RequeteRefuseeException(message);
            }
            throw new ServiceIndisponibleException(
                    "Le service UniShop a répondu en erreur (HTTP " + status + ") : " + message);
        } catch (ResourceAccessException ex) {
            throw serviceInjoignable(ex);
        }
    }

    public CommandeApi trouverCommande(int commandeId) {
        log.info("Appel du service Web UniShop : GET /api/commandes/{}", commandeId);
        try {
            CommandeApi commande = restClient.get()
                    .uri("/api/commandes/{id}", commandeId)
                    .retrieve()
                    .body(CommandeApi.class);
            if (commande == null) {
                throw new ServiceIndisponibleException("Le service UniShop a renvoyé une réponse vide pour la commande " + commandeId + ".");
            }
            log.info("Réponse UniShop : commande n°{} retrouvée, statut {}, montant {} TND",
                    commande.id(), commande.statut(), commande.montantTotal());
            return commande;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            String message = extraireMessage(ex);
            log.warn("Le service Web UniShop a répondu {} sur GET /api/commandes/{} : {}", status, commandeId, message);
            if (status == 404) {
                throw new CommandeIntrouvableException(message);
            }
            throw new ServiceIndisponibleException(
                    "Le service UniShop a répondu en erreur (HTTP " + status + ") : " + message);
        } catch (ResourceAccessException ex) {
            throw serviceInjoignable(ex);
        }
    }

    /** Contrôle de disponibilité du fournisseur utilisé par l'endpoint /api/orchestration/sante. */
    public DisponibiliteApi verifierSante() {
        long debut = System.nanoTime();
        try {
            restClient.get().uri("/api/produits").retrieve().toBodilessEntity();
            long latence = (System.nanoTime() - debut) / 1_000_000;
            return new DisponibiliteApi(true, "Service UniShop disponible (HTTP 200).", latence);
        } catch (RestClientResponseException ex) {
            long latence = (System.nanoTime() - debut) / 1_000_000;
            return new DisponibiliteApi(false,
                    "Service UniShop en erreur (HTTP " + ex.getStatusCode().value() + ").", latence);
        } catch (ResourceAccessException ex) {
            long latence = (System.nanoTime() - debut) / 1_000_000;
            return new DisponibiliteApi(false, "Service UniShop injoignable.", latence);
        }
    }

    private ServiceIndisponibleException serviceInjoignable(ResourceAccessException ex) {
        String cause = ex.getCause() != null && ex.getCause().getMessage() != null
                ? ex.getCause().getMessage()
                : ex.getMessage();
        log.warn("Le service Web UniShop est injoignable : {}", cause);
        return new ServiceIndisponibleException("Le service UniShop est injoignable (" + cause + ").", ex);
    }

    private String extraireMessage(RestClientResponseException ex) {
        String corps = ex.getResponseBodyAsString(StandardCharsets.UTF_8);
        if (corps != null && !corps.isBlank()) {
            try {
                JsonNode racine = objectMapper.readTree(corps);
                if (racine.hasNonNull("message")) {
                    return racine.get("message").asText();
                }
            } catch (Exception ignore) {
                // Le corps n'est pas du JSON normalisé : on retombe sur le libellé HTTP.
            }
        }
        return ex.getStatusText();
    }
}
