package tn.unishop.stock.domain;

import java.time.LocalDateTime;

public record Reservation(
        String reference,
        int produitId,
        int quantite,
        String statut,
        LocalDateTime dateCreation) {
}
