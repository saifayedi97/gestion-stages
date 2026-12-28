package tn.iit.stages.dto;

import java.time.LocalDateTime;
import java.util.Map;

/** Réponse JSON standardisée en cas d'erreur sur l'API REST. */
public record ApiErrorDto(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        Map<String, String> erreursChamps) {

    public static ApiErrorDto of(int status, String error, String message) {
        return new ApiErrorDto(LocalDateTime.now(), status, error, message, Map.of());
    }

    public static ApiErrorDto validation(String message, Map<String, String> erreursChamps) {
        return new ApiErrorDto(LocalDateTime.now(), 400, "Validation échouée", message, erreursChamps);
    }
}
