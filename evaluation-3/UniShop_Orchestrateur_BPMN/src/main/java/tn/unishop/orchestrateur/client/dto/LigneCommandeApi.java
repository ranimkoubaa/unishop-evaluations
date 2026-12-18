package tn.unishop.orchestrateur.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** Ligne de commande telle que renvoyee par l'API REST UniShop. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LigneCommandeApi(
        int produitId,
        String nomProduit,
        int quantite,
        BigDecimal prixUnitaire,
        BigDecimal sousTotal
) {
}
