package tn.unishop.orchestrateur.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Format normalisé des erreurs de l'API d'orchestration")
public record ErreurResponse(
        @Schema(example = "2026-12-18T02:15:03") LocalDateTime timestamp,
        @Schema(example = "400") int status,
        @Schema(example = "Bad Request") String error,
        @Schema(example = "Un ou plusieurs champs sont invalides.") String message,
        @Schema(example = "/api/orchestration/commandes") String path,
        List<ChampErreur> details
) {
    public record ChampErreur(
            @Schema(example = "email") String champ,
            @Schema(example = "L'adresse e-mail n'est pas valide.") String message
    ) {
    }
}
