package tn.unishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.unishop.domain.Produit;

import java.math.BigDecimal;

@Schema(description = "Produit du catalogue UniShop")
public record ProduitResponse(
        @Schema(example = "1") int id,
        @Schema(example = "Ordinateur portable") String nom,
        @Schema(example = "Ordinateur portable pour les études et le développement.") String description,
        @Schema(example = "1899.00") BigDecimal prix,
        @Schema(example = "Informatique") String categorie,
        @Schema(example = "12") int stock
) {
    public static ProduitResponse from(Produit produit) {
        return new ProduitResponse(
                produit.getId(),
                produit.getNom(),
                produit.getDescription(),
                produit.getPrix(),
                produit.getCategorie(),
                produit.getStock()
        );
    }
}
