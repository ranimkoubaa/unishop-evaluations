package tn.unishop.stock.exception;

public class StockInsuffisantException extends RuntimeException {

    private final int produitId;
    private final int quantiteDemandee;
    private final int quantiteDisponible;

    public StockInsuffisantException(int produitId, int quantiteDemandee, int quantiteDisponible) {
        super("Stock insuffisant pour le produit " + produitId + " : "
                + quantiteDemandee + " demandé(s), " + quantiteDisponible + " disponible(s).");
        this.produitId = produitId;
        this.quantiteDemandee = quantiteDemandee;
        this.quantiteDisponible = quantiteDisponible;
    }

    public int getProduitId() {
        return produitId;
    }

    public int getQuantiteDemandee() {
        return quantiteDemandee;
    }

    public int getQuantiteDisponible() {
        return quantiteDisponible;
    }
}
