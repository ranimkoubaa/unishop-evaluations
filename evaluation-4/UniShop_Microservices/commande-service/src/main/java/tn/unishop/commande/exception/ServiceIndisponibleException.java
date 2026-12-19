package tn.unishop.commande.exception;

public class ServiceIndisponibleException extends RuntimeException {

    private final String service;
    private final Integer commandeId;

    public ServiceIndisponibleException(String service, String message, Integer commandeId) {
        super(message);
        this.service = service;
        this.commandeId = commandeId;
    }

    public String getService() {
        return service;
    }

    public Integer getCommandeId() {
        return commandeId;
    }
}
