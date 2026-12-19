package tn.unishop.stock.exception;

public class StockIntrouvableException extends RuntimeException {

    public StockIntrouvableException(int produitId) {
        super("Stock introuvable pour le produit : id " + produitId + ".");
    }
}
