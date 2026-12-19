package tn.unishop.stock.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tn.unishop.stock.exception.ConflitReservationException;
import tn.unishop.stock.exception.ReservationIntrouvableException;
import tn.unishop.stock.exception.StockInsuffisantException;
import tn.unishop.stock.exception.StockIntrouvableException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(StockIntrouvableException.class)
    public ResponseEntity<ErrorResponse> stockIntrouvable(StockIntrouvableException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(404, "Not Found", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(ReservationIntrouvableException.class)
    public ResponseEntity<ErrorResponse> reservationIntrouvable(ReservationIntrouvableException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(404, "Not Found", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(StockInsuffisantException.class)
    public ResponseEntity<ErrorResponse> stockInsuffisant(StockInsuffisantException ex, HttpServletRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("produitId", String.valueOf(ex.getProduitId()));
        details.put("quantiteDemandee", String.valueOf(ex.getQuantiteDemandee()));
        details.put("quantiteDisponible", String.valueOf(ex.getQuantiteDisponible()));
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(409, "Conflict", ex.getMessage(), request.getRequestURI(), details));
    }

    @ExceptionHandler(ConflitReservationException.class)
    public ResponseEntity<ErrorResponse> conflitReservation(ConflitReservationException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(409, "Conflict", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> requeteInvalide(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        for (FieldError erreur : ex.getBindingResult().getFieldErrors()) {
            details.putIfAbsent(erreur.getField(), erreur.getDefaultMessage());
        }
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(400, "Bad Request", "Un ou plusieurs champs sont invalides.",
                        request.getRequestURI(), details));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> jsonInvalide(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(400, "Bad Request", "Le corps JSON de la requête est invalide.",
                        request.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> parametreInvalide(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(400, "Bad Request", "Paramètre invalide : " + ex.getName() + ".",
                        request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> erreurInterne(Exception ex, HttpServletRequest request) {
        log.error("Erreur interne du service stock", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, "Internal Server Error",
                        "Une erreur interne est survenue dans le service stock.", request.getRequestURI()));
    }
}
