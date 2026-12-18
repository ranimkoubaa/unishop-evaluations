package tn.unishop.exception;

public class StockInsuffisantException extends RuntimeException {

    private final int produitId;
    private final int quantiteDemandee;
    private final int stockDisponible;

    public StockInsuffisantException(int produitId, int quantiteDemandee, int stockDisponible) {
        super("Stock insuffisant pour le produit " + produitId
                + " : quantité demandée " + quantiteDemandee
                + ", stock disponible " + stockDisponible + ".");
        this.produitId = produitId;
        this.quantiteDemandee = quantiteDemandee;
        this.stockDisponible = stockDisponible;
    }

    public int getProduitId() {
        return produitId;
    }

    public int getQuantiteDemandee() {
        return quantiteDemandee;
    }

    public int getStockDisponible() {
        return stockDisponible;
    }
}
