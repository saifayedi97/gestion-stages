package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import tn.iit.stages.model.Reunion;

public record ReunionRequest(
        @NotNull(message = "L'identifiant de l'enseignant est obligatoire") Long enseignantId,
        @NotNull(message = "La date de la réunion est obligatoire") LocalDateTime dateHeure,
        @NotBlank(message = "Le lieu est obligatoire") String lieu,
        @NotBlank(message = "L'ordre du jour est obligatoire") @Size(max = 500) String ordreDuJour,
        @Size(max = 2000) String compteRendu) {

    public Reunion versEntite() {
        Reunion r = new Reunion(dateHeure, lieu, ordreDuJour);
        r.setCompteRendu(compteRendu);
        return r;
    }
}
