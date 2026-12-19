package tn.unishop.commande.domain;

import java.math.BigDecimal;

public record LigneCommande(
        int produitId,
        String nomProduit,
        int quantite,
        BigDecimal prixUnitaire) {
}
