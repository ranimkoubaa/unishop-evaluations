package tn.unishop.produit.web;

import tn.unishop.produit.domain.Produit;

import java.math.BigDecimal;

public record ProduitResponse(
        int id,
        String nom,
        String description,
        BigDecimal prix,
        String categorie) {

    public static ProduitResponse from(Produit produit) {
        return new ProduitResponse(
                produit.id(),
                produit.nom(),
                produit.description(),
                produit.prix(),
                produit.categorie());
    }
}
