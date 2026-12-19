package tn.unishop.commande.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReservationApi(
        String reference,
        int produitId,
        int quantite,
        int quantiteRestante,
        String statut) {
}
