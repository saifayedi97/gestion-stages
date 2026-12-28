package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import tn.iit.stages.model.Stage;

public record StageCreateRequest(
        @NotBlank(message = "Le sujet est obligatoire") @Size(max = 200) String sujet,
        @Size(max = 2000) String description,
        @NotNull(message = "La date de début est obligatoire") LocalDate dateDebut,
        @NotNull(message = "La date de fin est obligatoire") LocalDate dateFin,
        @NotNull(message = "L'étudiant est obligatoire") Long etudiantId,
        @NotNull(message = "L'entreprise est obligatoire") Long entrepriseId) {

    public Stage versEntite() {
        Stage s = new Stage(sujet, dateDebut, dateFin);
        s.setDescription(description);
        return s;
    }
}
