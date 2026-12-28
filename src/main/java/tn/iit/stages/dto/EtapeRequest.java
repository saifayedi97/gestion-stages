package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import tn.iit.stages.model.Etape;

public record EtapeRequest(
        @NotNull(message = "L'identifiant de l'enseignant est obligatoire") Long enseignantId,
        @NotBlank(message = "Le titre est obligatoire") String titre,
        @Positive(message = "L'ordre doit être positif") int ordre,
        LocalDate dateLimite) {

    public Etape versEntite() {
        return new Etape(titre, ordre, dateLimite);
    }
}
