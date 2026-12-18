package tn.unishop.orchestrateur.client.exception;

/** Le service UniShop est injoignable, trop lent ou en erreur serveur (5xx). */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String message) {
        super(message);
    }

    public ServiceIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
