package tn.unishop.produit.domain;

import java.math.BigDecimal;

public record Produit(
        int id,
        String nom,
        String description,
        BigDecimal prix,
        String categorie) {
}
