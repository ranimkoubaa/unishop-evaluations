package tn.unishop.orchestrateur.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tn.unishop.orchestrateur.exception.ProcessusIntrouvableException;
import tn.unishop.orchestrateur.web.dto.ErreurResponse;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ProcessusIntrouvableException.class)
    public ResponseEntity<ErreurResponse> gererProcessusIntrouvable(ProcessusIntrouvableException ex, HttpServletRequest requete) {
        return reponse(HttpStatus.NOT_FOUND, ex.getMessage(), requete, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurResponse> gererValidation(MethodArgumentNotValidException ex, HttpServletRequest requete) {
        List<ErreurResponse.ChampErreur> details = ex.getBindingResult().getFieldErrors().stream()
                .map(erreur -> new ErreurResponse.ChampErreur(erreur.getField(), erreur.getDefaultMessage()))
                .sorted(Comparator.comparing(ErreurResponse.ChampErreur::champ))
                .toList();
        return reponse(HttpStatus.BAD_REQUEST, "Un ou plusieurs champs sont invalides.", requete, details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErreurResponse> gererContrainte(ConstraintViolationException ex, HttpServletRequest requete) {
        List<ErreurResponse.ChampErreur> details = ex.getConstraintViolations().stream()
                .map(violation -> new ErreurResponse.ChampErreur(
                        violation.getPropertyPath().toString(),
                        violation.getMessage()))
                .toList();
        return reponse(HttpStatus.BAD_REQUEST, "Un ou plusieurs champs sont invalides.", requete, details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErreurResponse> gererJsonInvalide(HttpMessageNotReadableException ex, HttpServletRequest requete) {
        return reponse(HttpStatus.BAD_REQUEST, "Le corps de la requête JSON est invalide ou mal formé.", requete, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErreurResponse> gererTypeInvalide(MethodArgumentTypeMismatchException ex, HttpServletRequest requete) {
        String message = "Valeur invalide pour le paramètre '" + ex.getName() + "'.";
        return reponse(HttpStatus.BAD_REQUEST, message, requete, null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErreurResponse> gererParametreManquant(MissingServletRequestParameterException ex, HttpServletRequest requete) {
        String message = "Le paramètre '" + ex.getParameterName() + "' est obligatoire.";
        return reponse(HttpStatus.BAD_REQUEST, message, requete, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErreurResponse> gererRessourceInconnue(NoResourceFoundException ex, HttpServletRequest requete) {
        return reponse(HttpStatus.NOT_FOUND, "Ressource introuvable : " + requete.getRequestURI(), requete, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErreurResponse> gererErreurInattendue(Exception ex, HttpServletRequest requete) {
        log.error("Erreur interne sur {} : {}", requete.getRequestURI(), ex.getMessage(), ex);
        return reponse(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.", requete, null);
    }

    private ResponseEntity<ErreurResponse> reponse(
            HttpStatus statut,
            String message,
            HttpServletRequest requete,
            List<ErreurResponse.ChampErreur> details
    ) {
        ErreurResponse corps = new ErreurResponse(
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
