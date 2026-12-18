package tn.unishop.orchestrateur.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

/** Representation du contrat Commande expose par l'API REST UniShop (Evaluation 2). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CommandeApi(
        int id,
        int clientId,
        String nomClient,
        String emailClient,
        String dateCommande,
        String statut,
        BigDecimal montantTotal,
        List<LigneCommandeApi> lignes
) {
}
