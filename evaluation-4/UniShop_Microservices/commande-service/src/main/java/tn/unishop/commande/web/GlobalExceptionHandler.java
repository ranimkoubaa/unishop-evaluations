package tn.unishop.commande.web;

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
import tn.unishop.commande.exception.CommandeIntrouvableException;
import tn.unishop.commande.exception.ProduitIntrouvableException;
import tn.unishop.commande.exception.ServiceIndisponibleException;
import tn.unishop.commande.exception.StockInsuffisantException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ProduitIntrouvableException.class)
    public ResponseEntity<ErrorResponse> produitIntrouvable(ProduitIntrouvableException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(404, "Not Found", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(CommandeIntrouvableException.class)
    public ResponseEntity<ErrorResponse> commandeIntrouvable(CommandeIntrouvableException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(404, "Not Found", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(StockInsuffisantException.class)
    public ResponseEntity<ErrorResponse> stockInsuffisant(StockInsuffisantException ex, HttpServletRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("produitId", String.valueOf(ex.getProduitId()));
        details.put("quantiteDemandee", String.valueOf(ex.getQuantiteDemandee()));
        if (ex.getQuantiteDisponible() != null) {
            details.put("quantiteDisponible", String.valueOf(ex.getQuantiteDisponible()));
        }
        if (ex.getCommandeId() != null) {
            details.put("commandeId", String.valueOf(ex.getCommandeId()));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(409, "Conflict",
                        "Stock insuffisant pour le produit " + ex.getProduitId() + " : "
                                + ex.getQuantiteDemandee() + " demandé(s).",
                        request.getRequestURI(), details));
    }

    @ExceptionHandler(ServiceIndisponibleException.class)
    public ResponseEntity<ErrorResponse> serviceIndisponible(ServiceIndisponibleException ex, HttpServletRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("service", ex.getService());
        if (ex.getCommandeId() != null) {
            details.put("commandeId", String.valueOf(ex.getCommandeId()));
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ErrorResponse.of(503, "Service Unavailable", ex.getMessage(), request.getRequestURI(), details));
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
        log.error("Erreur interne du service commande", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, "Internal Server Error",
                        "Une erreur interne est survenue dans le service commande.", request.getRequestURI()));
    }
}
