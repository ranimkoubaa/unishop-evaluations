package tn.unishop.stock.exception;

public class ReservationIntrouvableException extends RuntimeException {

    public ReservationIntrouvableException(String reference) {
        super("Réservation introuvable : référence " + reference + ".");
    }
}
