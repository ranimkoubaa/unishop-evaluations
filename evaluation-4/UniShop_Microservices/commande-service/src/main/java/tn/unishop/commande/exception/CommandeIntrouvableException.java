package tn.unishop.commande.exception;

public class CommandeIntrouvableException extends RuntimeException {

    public CommandeIntrouvableException(int id) {
        super("Commande introuvable : id " + id + ".");
    }
}
