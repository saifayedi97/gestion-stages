package tn.iit.stages.dto;

import java.time.LocalDate;
import tn.iit.stages.model.Etape;
import tn.iit.stages.model.StatutEtape;

public record EtapeDto(
        Long id,
        String titre,
        int ordre,
        LocalDate dateLimite,
        StatutEtape statut,
        LocalDate dateValidation) {

    public static EtapeDto depuis(Etape e) {
        return new EtapeDto(
                e.getId(), e.getTitre(), e.getOrdre(),
                e.getDateLimite(), e.getStatut(), e.getDateValidation());
    }
}
