package tn.unishop.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tn.unishop.dto.ErrorResponse;
import tn.unishop.exception.CommandeIntrouvableException;
import tn.unishop.exception.ProduitIntrouvableException;
import tn.unishop.exception.StockInsuffisantException;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({ProduitIntrouvableException.class, CommandeIntrouvableException.class})
    public ResponseEntity<ErrorResponse> gererRessourceIntrouvable(RuntimeException ex, HttpServletRequest requete) {
        return reponse(HttpStatus.NOT_FOUND, ex.getMessage(), requete, null);
    }

    @ExceptionHandler(StockInsuffisantException.class)
    public ResponseEntity<ErrorResponse> gererStockInsuffisant(StockInsuffisantException ex, HttpServletRequest requete) {
        return reponse(HttpStatus.CONFLICT, ex.getMessage(), requete, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> gererValidation(MethodArgumentNotValidException ex, HttpServletRequest requete) {
        List<ErrorResponse.ChampErreur> details = ex.getBindingResult().getFieldErrors().stream()
                .map(erreur -> new ErrorResponse.ChampErreur(erreur.getField(), erreur.getDefaultMessage()))
                .sorted(Comparator.comparing(ErrorResponse.ChampErreur::champ))
                .toList();
        return reponse(HttpStatus.BAD_REQUEST, "Un ou plusieurs champs sont invalides.", requete, details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> gererContrainte(ConstraintViolationException ex, HttpServletRequest requete) {
        List<ErrorResponse.ChampErreur> details = ex.getConstraintViolations().stream()
                .map(violation -> new ErrorResponse.ChampErreur(
                        violation.getPropertyPath().toString(),
                        violation.getMessage()))
                .toList();
        return reponse(HttpStatus.BAD_REQUEST, "Un ou plusieurs champs sont invalides.", requete, details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> gererJsonInvalide(HttpMessageNotReadableException ex, HttpServletRequest requete) {
        return reponse(HttpStatus.BAD_REQUEST, "Le corps de la requête JSON est invalide ou mal formé.", requete, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> gererTypeInvalide(MethodArgumentTypeMismatchException ex, HttpServletRequest requete) {
        String message = "Valeur invalide pour le paramètre '" + ex.getName() + "'.";
        return reponse(HttpStatus.BAD_REQUEST, message, requete, null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> gererParametreManquant(MissingServletRequestParameterException ex, HttpServletRequest requete) {
        String message = "Le paramètre '" + ex.getParameterName() + "' est obligatoire.";
        return reponse(HttpStatus.BAD_REQUEST, message, requete, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> gererMethodeNonSupportee(HttpRequestMethodNotSupportedException ex, HttpServletRequest requete) {
        return reponse(HttpStatus.METHOD_NOT_ALLOWED, "Méthode HTTP non supportée pour cette ressource.", requete, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> gererRessourceInconnue(NoResourceFoundException ex, HttpServletRequest requete) {
        return reponse(HttpStatus.NOT_FOUND, "Ressource introuvable : " + requete.getRequestURI(), requete, null);
    }

    /**
     * Une panne MySQL peut se manifester avant l'exécution du SQL, lorsque le gestionnaire
     * de transaction n'arrive pas à obtenir une connexion (CannotCreateTransactionException),
     * ou pendant le SQL (DataAccessException). Les deux cas produisent un 503.
     */
    @ExceptionHandler({DataAccessException.class, CannotCreateTransactionException.class})
    public ResponseEntity<ErrorResponse> gererBaseIndisponible(Exception ex, HttpServletRequest requete) {
        log.error("Erreur d'accès à la base de données sur {} : {}", requete.getRequestURI(), ex.getMessage());
        return reponse(HttpStatus.SERVICE_UNAVAILABLE,
                "La base de données est momentanément indisponible. Veuillez réessayer plus tard.",
                requete, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> gererErreurInattendue(Exception ex, HttpServletRequest requete) {
        log.error("Erreur interne sur {} : {}", requete.getRequestURI(), ex.getMessage(), ex);
        return reponse(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.", requete, null);
    }

    private ResponseEntity<ErrorResponse> reponse(
            HttpStatus statut,
            String message,
            HttpServletRequest requete,
            List<ErrorResponse.ChampErreur> details
    ) {
        ErrorResponse corps = new ErrorResponse(
                LocalDateTime.now(),
                statut.value(),
                statut.getReasonPhrase(),
                message,
                requete.getRequestURI(),
                details
        );
        return ResponseEntity.status(statut).body(corps);
    }
}
