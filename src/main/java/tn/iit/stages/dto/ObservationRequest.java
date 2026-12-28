package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.TypeObservation;

public record ObservationRequest(
        @NotNull(message = "L'identifiant de l'enseignant est obligatoire") Long enseignantId,
        @NotNull(message = "Le type est obligatoire") TypeObservation type,
        @NotBlank(message = "Le contenu est obligatoire") @Size(max = 2000) String contenu) {

    public Observation versEntite() {
        return new Observation(type, contenu);
    }
}
