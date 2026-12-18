package tn.unishop.orchestrateur.exception;

/** Aucune instance de processus ne correspond à l'identifiant demandé. */
public class ProcessusIntrouvableException extends RuntimeException {

    public ProcessusIntrouvableException(String message) {
        super(message);
    }
}
