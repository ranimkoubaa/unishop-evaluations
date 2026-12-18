package tn.unishop.orchestrateur.client.dto;

/** Corps JSON envoye au service Web POST /api/commandes d'UniShop. */
public record CommandeRequeteApi(
        Integer produitId,
        String nom,
        String email,
        Integer quantite
) {
}
