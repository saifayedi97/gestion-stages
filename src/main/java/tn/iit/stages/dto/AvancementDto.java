package tn.iit.stages.dto;

import java.time.LocalDateTime;
import tn.iit.stages.model.Avancement;

public record AvancementDto(
        Long id,
        int pourcentage,
        String description,
        LocalDateTime dateDeclaration) {

    public static AvancementDto depuis(Avancement a) {
        return new AvancementDto(a.getId(), a.getPourcentage(), a.getDescription(), a.getDateDeclaration());
    }
}
