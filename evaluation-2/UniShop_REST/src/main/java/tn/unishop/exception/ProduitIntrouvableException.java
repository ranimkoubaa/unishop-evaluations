package tn.unishop.exception;

public class ProduitIntrouvableException extends RuntimeException {

    public ProduitIntrouvableException(int id) {
        super("Produit introuvable : id " + id + ".");
    }
}
