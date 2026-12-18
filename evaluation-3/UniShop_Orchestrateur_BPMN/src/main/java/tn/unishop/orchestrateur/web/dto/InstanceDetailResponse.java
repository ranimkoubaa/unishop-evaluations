package tn.unishop.orchestrateur.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(description = "Détail d'une instance : résultat, trace des activités et variables du processus")
public record InstanceDetailResponse(
        ResultatOrchestrationResponse resultat,
        Map<String, Object> variables
) {
}
