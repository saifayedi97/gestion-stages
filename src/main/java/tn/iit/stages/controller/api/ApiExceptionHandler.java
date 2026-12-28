package tn.iit.stages.controller.api;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tn.iit.stages.dto.ApiErrorDto;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;

/** Traduit les exceptions métier et de validation en réponses JSON normalisées pour l'API REST. */
@RestControllerAdvice(basePackages = "tn.iit.stages.controller.api")
public class ApiExceptionHandler {

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ApiErrorDto> gererIntrouvable(RessourceIntrouvableException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorDto.of(404, "Ressource introuvable", ex.getMessage()));
    }

    @ExceptionHandler(RegleMetierException.class)
    public ResponseEntity<ApiErrorDto> gererRegleMetier(RegleMetierException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiErrorDto.of(409, "Règle métier non respectée", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorDto> gererValidation(MethodArgumentNotValidException ex) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            erreurs.putIfAbsent(err.getField(), err.getDefaultMessage());
        }
        return ResponseEntity.badRequest()
                .body(ApiErrorDto.validation("Les données fournies sont invalides", erreurs));
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<ApiErrorDto> gererRequeteInvalide(Exception ex) {
        return ResponseEntity.badRequest()
                .body(ApiErrorDto.of(400, "Requête invalide",
                        "Le corps ou les paramètres de la requête sont absents ou mal formés"));
    }

    /** Dernier rempart : contrainte de la base enfreinte, par exemple par deux saisies simultanées. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorDto> gererConflitBase(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiErrorDto.of(409, "Conflit avec la base de données",
                        "La base de données a refusé l'opération : valeur en double, trop longue ou encore utilisée"));
    }
}
