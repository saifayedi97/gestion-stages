package tn.iit.stages.dto;

import java.time.LocalDateTime;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.TypeObservation;

public record ObservationDto(
        Long id,
        TypeObservation type,
        String contenu,
        LocalDateTime dateCreation) {

    public static ObservationDto depuis(Observation o) {
        return new ObservationDto(o.getId(), o.getType(), o.getContenu(), o.getDateCreation());
    }
}
