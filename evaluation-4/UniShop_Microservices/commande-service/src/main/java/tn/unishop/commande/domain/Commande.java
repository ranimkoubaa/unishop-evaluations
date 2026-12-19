package tn.unishop.commande.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record Commande(
        int id,
        String nomClient,
        String email,
        LocalDateTime dateCommande,
        String statut,
        String motif,
        BigDecimal montantTotal,
        String reservationRef,
        List<LigneCommande> lignes) {
}
