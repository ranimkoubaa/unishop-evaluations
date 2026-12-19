package tn.unishop.commande.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CommandeRequest(
        @NotNull(message = "Le produit est obligatoire.")
        @Min(value = 1, message = "L'identifiant du produit doit être positif.")
        Integer produitId,

        @NotBlank(message = "Le nom du client est obligatoire.")
        @Size(max = 120, message = "Le nom ne doit pas dépasser 120 caractères.")
        String nom,

        @NotBlank(message = "L'adresse e-mail est obligatoire.")
        @Email(message = "L'adresse e-mail n'est pas valide.")
        @Size(max = 180, message = "L'adresse e-mail ne doit pas dépasser 180 caractères.")
        String email,

        @NotNull(message = "La quantité est obligatoire.")
        @Min(value = 1, message = "La quantité doit être au moins égale à 1.")
        Integer quantite) {
}
