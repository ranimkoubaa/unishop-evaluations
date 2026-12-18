package tn.unishop.orchestrateur.client.dto;

/** Resultat du controle de disponibilite du service Web UniShop. */
public record DisponibiliteApi(
        boolean disponible,
        String message,
        long latenceMs
) {
}
