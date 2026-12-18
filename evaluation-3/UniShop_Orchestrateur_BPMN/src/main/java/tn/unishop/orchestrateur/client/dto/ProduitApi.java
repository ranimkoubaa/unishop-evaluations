package tn.unishop.orchestrateur.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** Representation du contrat Produit expose par l'API REST UniShop (Evaluation 2). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProduitApi(
        int id,
        String nom,
        String description,
        BigDecimal prix,
        String categorie,
        int stock
) {
}
