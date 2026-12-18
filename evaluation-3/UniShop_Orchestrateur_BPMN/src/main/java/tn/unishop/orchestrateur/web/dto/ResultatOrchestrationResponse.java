package tn.unishop.orchestrateur.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Schema(description = "Résultat complet de l'exécution du processus de commande UniShop")
public record ResultatOrchestrationResponse(
        @Schema(example = "4f1c2b9e-0a4c-11f1-9b7a-0242ac120002") String processInstanceId,
        @Schema(example = "CMD-7d4a0e3c-6f1d-4a2f-8e5b-0c9f2d8b7a11") String businessKey,
        @Schema(example = "Ranim Koubaa") String nom,
        @Schema(example = "ranim.koubaa@example.tn") String email,
        @Schema(description = "CONFIRMEE, REFUSEE, PRODUIT_INTROUVABLE, SERVICE_INDISPONIBLE ou EN_COURS", example = "CONFIRMEE")
        String statut,
        @Schema(description = "STOCK_INSUFFISANT, PRODUIT_INTROUVABLE, CREATION_REFUSEE ou SERVICE_INDISPONIBLE", example = "null")
        String motifRefus,
        @Schema(example = "Confirmation envoyée à Ranim Koubaa (ranim.koubaa@example.tn) pour la commande n°3 d'un montant de 49.90 TND.")
        String message,
        @Schema(example = "3") Integer commandeId,
        @Schema(example = "Souris sans fil") String nomProduit,
        @Schema(example = "1") Integer quantite,
        @Schema(example = "49.90") BigDecimal prixUnitaire,
        @Schema(example = "49.90") BigDecimal montantTotal,
        @Schema(description = "Stock du produit au moment de la vérification initiale", example = "38") Integer stockDisponible,
        @Schema(description = "Stock du produit relu après la création de la commande", example = "37") Integer stockRestant,
        @Schema(example = "2026-12-18T02:15:03") String dateCommande,
        @Schema(example = "Confirmation envoyée à Ranim Koubaa (ranim.koubaa@example.tn) pour la commande n°3 d'un montant de 49.90 TND.")
        String notification,
        @Schema(example = "true") boolean serviceUnishopDisponible,
        @Schema(example = "2026-12-18T02:15:03.110Z") Instant debut,
        @Schema(example = "2026-12-18T02:15:03.268Z") Instant fin,
        @Schema(example = "158") Long dureeMs,
        List<EtapeResponse> etapes
) {
}
