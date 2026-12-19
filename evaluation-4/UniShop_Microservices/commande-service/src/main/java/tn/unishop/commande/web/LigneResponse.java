package tn.unishop.commande.web;

import tn.unishop.commande.domain.LigneCommande;

import java.math.BigDecimal;

public record LigneResponse(
        int produitId,
        String nomProduit,
        int quantite,
        BigDecimal prixUnitaire,
        BigDecimal sousTotal) {

    public static LigneResponse from(LigneCommande ligne) {
        return new LigneResponse(
                ligne.produitId(),
                ligne.nomProduit(),
                ligne.quantite(),
                ligne.prixUnitaire(),
                ligne.prixUnitaire().multiply(BigDecimal.valueOf(ligne.quantite())));
    }
}
