package tn.unishop.stock.web;

public record ReservationResponse(
        String reference,
        int produitId,
        int quantite,
        int quantiteRestante,
        String statut) {
}
