package tn.unishop.orchestrateur.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "État de disponibilité du service Web UniShop vu par l'orchestrateur")
public record SanteResponse(
        @Schema(example = "true") boolean unishopDisponible,
        @Schema(example = "Service UniShop disponible (HTTP 200).") String message,
        @Schema(example = "14") long latenceMs,
        Instant verifieLe
) {
}
