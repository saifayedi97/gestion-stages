package tn.iit.stages.dto;

import java.time.LocalDateTime;
import tn.iit.stages.model.Reunion;

public record ReunionDto(
        Long id,
        LocalDateTime dateHeure,
        String lieu,
        String ordreDuJour,
        String compteRendu) {

    public static ReunionDto depuis(Reunion r) {
        return new ReunionDto(
                r.getId(), r.getDateHeure(), r.getLieu(),
                r.getOrdreDuJour(), r.getCompteRendu());
    }
}
