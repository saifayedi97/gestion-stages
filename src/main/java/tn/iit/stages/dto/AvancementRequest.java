package tn.iit.stages.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.iit.stages.model.Avancement;

public record AvancementRequest(
        @NotNull(message = "L'identifiant de l'étudiant est obligatoire") Long etudiantId,
        @Min(value = 0, message = "Le pourcentage doit être compris entre 0 et 100")
        @Max(value = 100, message = "Le pourcentage doit être compris entre 0 et 100")
        int pourcentage,
        @NotBlank(message = "La description est obligatoire") @Size(max = 2000) String description) {

    public Avancement versEntite() {
        return new Avancement(pourcentage, description);
    }
}
