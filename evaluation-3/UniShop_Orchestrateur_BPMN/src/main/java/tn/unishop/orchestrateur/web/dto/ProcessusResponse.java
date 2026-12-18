package tn.unishop.orchestrateur.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Définition de processus BPMN déployée dans le moteur Camunda")
public record ProcessusResponse(
        @Schema(example = "processus-commande-unishop:1:9c1f...") String id,
        @Schema(example = "processus-commande-unishop") String cle,
        @Schema(example = "Processus de commande UniShop") String nom,
        @Schema(example = "1") int version,
        String deploymentId,
        @Schema(example = "bpmn/processus-commande-unishop.bpmn") String ressource,
        @Schema(example = "false") boolean suspendu
) {
}
