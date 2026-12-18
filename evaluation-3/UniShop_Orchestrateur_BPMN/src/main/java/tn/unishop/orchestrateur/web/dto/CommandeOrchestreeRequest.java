package tn.unishop.orchestrateur.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Demande de commande à orchestrer par le processus BPMN UniShop")
public record CommandeOrchestreeRequest(
        @Schema(description = "Identifiant du produit dans le catalogue UniShop", example = "2")
        @NotNull(message = "Le produit est obligatoire.")
        @Positive(message = "L'identifiant du produit doit être positif.")
        Integer produitId,

        @Schema(description = "Nom complet du client", example = "Ranim Koubaa")
        @NotBlank(message = "Le nom du client est obligatoire.")
        @Size(max = 120, message = "Le nom ne doit pas dépasser 120 caractères.")
        String nom,

        @Schema(description = "Adresse e-mail du client", example = "ranim.koubaa@example.tn")
        @NotBlank(message = "L'adresse e-mail est obligatoire.")
        @Email(
                regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$",
                message = "L'adresse e-mail n'est pas valide."
        )
        @Size(max = 180, message = "L'adresse e-mail ne doit pas dépasser 180 caractères.")
        String email,

        @Schema(description = "Quantité commandée", example = "1")
        @NotNull(message = "La quantité est obligatoire.")
        @Min(value = 1, message = "La quantité doit être au moins égale à 1.")
        Integer quantite
) {
}
