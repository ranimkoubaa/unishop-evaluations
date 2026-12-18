package tn.unishop.orchestrateur.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Etape executee par le processus BPMN")
public record EtapeResponse(
        @Schema(example = "2") int ordre,
        @Schema(example = "verifierProduit") String activityId,
        @Schema(example = "Vérifier le produit") String nom,
        @Schema(example = "serviceTask") String type,
        @Schema(example = "2026-12-18T02:15:03.120Z") Instant debut,
        @Schema(example = "2026-12-18T02:15:03.182Z") Instant fin,
        @Schema(example = "62") Long dureeMs
) {
}
