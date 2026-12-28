package tn.iit.stages.dto;

import java.time.LocalDateTime;
import tn.iit.stages.model.Livrable;

public record LivrableDto(
        Long id,
        String titre,
        String lien,
        String description,
        LocalDateTime dateDepot) {

    public static LivrableDto depuis(Livrable l) {
        return new LivrableDto(l.getId(), l.getTitre(), l.getLien(), l.getDescription(), l.getDateDepot());
    }
}
