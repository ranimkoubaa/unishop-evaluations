package tn.unishop.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record Commande(
        int id,
        int clientId,
        String nomClient,
        String emailClient,
        LocalDateTime dateCommande,
        String statut,
        BigDecimal montantTotal,
        List<LigneCommande> lignes
) {
}
