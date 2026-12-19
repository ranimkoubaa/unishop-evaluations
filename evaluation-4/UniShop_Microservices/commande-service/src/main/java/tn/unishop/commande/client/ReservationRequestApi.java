package tn.unishop.commande.client;

public record ReservationRequestApi(String reference, int produitId, int quantite) {
}
