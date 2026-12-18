package tn.unishop.domain;

import java.math.BigDecimal;

public record LigneCommande(
        int produitId,
        String nomProduit,
        int quantite,
        BigDecimal prixUnitaire,
        BigDecimal sousTotal
) {
}
