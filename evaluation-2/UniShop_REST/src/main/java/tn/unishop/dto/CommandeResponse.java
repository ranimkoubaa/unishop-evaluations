package tn.unishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.unishop.domain.Commande;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Commande enregistrée avec ses lignes")
public record CommandeResponse(
        @Schema(example = "1") int id,
        @Schema(example = "1") int clientId,
        @Schema(example = "Amélie Élève") String nomClient,
        @Schema(example = "amelie.eleve@example.tn") String emailClient,
        @Schema(example = "2026-12-17T15:02:11") LocalDateTime dateCommande,
        @Schema(example = "EN_ATTENTE") String statut,
        @Schema(example = "99.80") BigDecimal montantTotal,
        List<LigneCommandeResponse> lignes
) {
    public static CommandeResponse from(Commande commande) {
        return new CommandeResponse(
                commande.id(),
                commande.clientId(),
                commande.nomClient(),
                commande.emailClient(),
                commande.dateCommande(),
                commande.statut(),
                commande.montantTotal(),
                commande.lignes().stream().map(LigneCommandeResponse::from).toList()
        );
    }
}
