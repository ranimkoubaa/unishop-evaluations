package tn.unishop.orchestrateur.client.exception;

/** Le service UniShop a repondu 404 : le produit demande n'existe pas. */
public class ProduitIntrouvableException extends RuntimeException {

    public ProduitIntrouvableException(String message) {
        super(message);
    }
}
