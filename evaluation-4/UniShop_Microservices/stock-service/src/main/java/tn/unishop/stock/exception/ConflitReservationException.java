package tn.unishop.stock.exception;

public class ConflitReservationException extends RuntimeException {

    public ConflitReservationException(String reference, String raison) {
        super("La référence de réservation " + reference + " est déjà utilisée : " + raison + ".");
    }
}
