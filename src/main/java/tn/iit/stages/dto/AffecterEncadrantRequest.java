package tn.iit.stages.dto;

import jakarta.validation.constraints.NotNull;

public record AffecterEncadrantRequest(
        @NotNull(message = "L'identifiant de l'enseignant est obligatoire") Long enseignantId) {
}
