package tn.unishop.commande.exception;

public class StockInsuffisantException extends RuntimeException {

    private final int produitId;
    private final int quantiteDemandee;
    private final Integer quantiteDisponible;
    private final Integer commandeId;

    public StockInsuffisantException(int produitId, int quantiteDemandee, Integer quantiteDisponible, Integer commandeId) {
        super("Stock insuffisant pour le produit " + produitId + " : " + quantiteDemandee + " demandé(s).");
        this.produitId = produitId;
        this.quantiteDemandee = quantiteDemandee;
        this.quantiteDisponible = quantiteDisponible;
        this.commandeId = commandeId;
    }

    public int getProduitId() {
        return produitId;
    }

    public int getQuantiteDemandee() {
        return quantiteDemandee;
    }

    public Integer getQuantiteDisponible() {
        return quantiteDisponible;
    }

    public Integer getCommandeId() {
        return commandeId;
    }
}
