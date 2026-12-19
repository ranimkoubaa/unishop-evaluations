package tn.unishop.commande.web;

import tn.unishop.commande.domain.Commande;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CommandeResponse(
        int id,
        String nomClient,
        String email,
        LocalDateTime dateCommande,
        String statut,
        String motif,
        BigDecimal montantTotal,
        String reservationRef,
        List<LigneResponse> lignes) {

    public static CommandeResponse from(Commande commande) {
        return new CommandeResponse(
                commande.id(),
                commande.nomClient(),
                commande.email(),
                commande.dateCommande(),
                commande.statut(),
                commande.motif(),
                commande.montantTotal(),
                commande.reservationRef(),
                commande.lignes().stream().map(LigneResponse::from).toList());
    }
}
