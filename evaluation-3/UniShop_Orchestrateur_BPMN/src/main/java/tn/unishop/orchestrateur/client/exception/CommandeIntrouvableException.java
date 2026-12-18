package tn.unishop.orchestrateur.client.exception;

/** Le service UniShop a repondu 404 : la commande a verifier est introuvable. */
public class CommandeIntrouvableException extends RuntimeException {

    public CommandeIntrouvableException(String message) {
        super(message);
    }
}
