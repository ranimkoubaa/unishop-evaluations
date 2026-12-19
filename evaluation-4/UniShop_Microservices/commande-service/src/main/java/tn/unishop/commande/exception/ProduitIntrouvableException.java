package tn.unishop.commande.exception;

public class ProduitIntrouvableException extends RuntimeException {

    public ProduitIntrouvableException(int produitId) {
        super("Produit introuvable : id " + produitId + ".");
    }

    public ProduitIntrouvableException(String message) {
        super(message);
    }
}
