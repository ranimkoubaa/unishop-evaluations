package tn.unishop.stock.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ReservationRequest(
        @NotBlank(message = "La référence est obligatoire.")
        @Size(max = 64, message = "La référence ne doit pas dépasser 64 caractères.")
        @Pattern(regexp = "[A-Za-z0-9_-]{3,64}",
                message = "La référence doit contenir entre 3 et 64 caractères alphanumériques, tiret ou underscore.")
        String reference,

        @NotNull(message = "Le produit est obligatoire.")
        @Min(value = 1, message = "L'identifiant du produit doit être positif.")
        Integer produitId,

        @NotNull(message = "La quantité est obligatoire.")
        @Min(value = 1, message = "La quantité doit être au moins égale à 1.")
        Integer quantite) {
}
