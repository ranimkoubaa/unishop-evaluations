package tn.unishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Format normalise des erreurs de l'API")
public record ErrorResponse(
        @Schema(example = "2026-12-17T15:02:11") LocalDateTime timestamp,
        @Schema(example = "404") int status,
        @Schema(example = "Not Found") String error,
        @Schema(example = "Produit introuvable : id 99.") String message,
        @Schema(example = "/api/produits/99") String path,
        List<ChampErreur> details
) {
    public record ChampErreur(
            @Schema(example = "email") String champ,
            @Schema(example = "L'adresse e-mail n'est pas valide.") String message
    ) {
    }
}
