package tn.unishop.commande.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProduitApi(
        int id,
        String nom,
        String description,
        BigDecimal prix,
        String categorie) {
}
