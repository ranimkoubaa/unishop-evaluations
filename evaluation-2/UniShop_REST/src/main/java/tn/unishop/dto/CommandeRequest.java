package tn.unishop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Donnees pour creer une commande")
public record CommandeRequest(
        @Schema(description = "Identifiant du produit", example = "2")
        @NotNull(message = "Le produit est obligatoire.")
        @Positive(message = "L'identifiant du produit doit être positif.")
        Integer produitId,

        @Schema(description = "Nom complet du client", example = "Amélie Élève")
        @NotBlank(message = "Le nom du client est obligatoire.")
        @Size(max = 120, message = "Le nom ne doit pas dépasser 120 caractères.")
        String nom,

        @Schema(description = "Adresse e-mail du client", example = "amelie.eleve@example.tn")
        @NotBlank(message = "L'adresse e-mail est obligatoire.")
        @Email(
                regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$",
                message = "L'adresse e-mail n'est pas valide."
        )
        @Size(max = 180, message = "L'adresse e-mail ne doit pas depasser 180 caracteres.")
        String email,

        @Schema(description = "Quantité commandée", example = "2")
        @NotNull(message = "La quantité est obligatoire.")
        @Min(value = 1, message = "La quantité doit être au moins égale à 1.")
        Integer quantite
) {
}
