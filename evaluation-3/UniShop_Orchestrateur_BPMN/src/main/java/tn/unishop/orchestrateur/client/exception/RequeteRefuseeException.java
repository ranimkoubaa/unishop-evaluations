package tn.unishop.orchestrateur.client.exception;

/** Le service UniShop a repondu 400 : la requete a ete refusee par la validation du fournisseur. */
public class RequeteRefuseeException extends RuntimeException {

    public RequeteRefuseeException(String message) {
        super(message);
    }
}
