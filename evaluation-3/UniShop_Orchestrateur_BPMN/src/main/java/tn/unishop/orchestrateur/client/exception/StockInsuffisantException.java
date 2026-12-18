package tn.unishop.orchestrateur.client.exception;

/** Le service UniShop a repondu 409 : le stock est insuffisant pour la quantite demandee. */
public class StockInsuffisantException extends RuntimeException {

    public StockInsuffisantException(String message) {
        super(message);
    }
}
