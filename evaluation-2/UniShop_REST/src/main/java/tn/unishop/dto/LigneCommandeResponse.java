package tn.unishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.unishop.domain.LigneCommande;

import java.math.BigDecimal;

@Schema(description = "Ligne d'une commande")
public record LigneCommandeResponse(
        @Schema(example = "2") int produitId,
        @Schema(example = "Souris sans fil") String nomProduit,
        @Schema(example = "2") int quantite,
        @Schema(example = "49.90") BigDecimal prixUnitaire,
        @Schema(example = "99.80") BigDecimal sousTotal
) {
    public static LigneCommandeResponse from(LigneCommande ligne) {
        return new LigneCommandeResponse(
                ligne.produitId(),
                ligne.nomProduit(),
                ligne.quantite(),
                ligne.prixUnitaire(),
                ligne.sousTotal()
        );
    }
}
