package tn.iit.stages.dto;

import java.time.LocalDate;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutStage;

public record StageDto(
        Long id,
        String sujet,
        String description,
        LocalDate dateDebut,
        LocalDate dateFin,
        StatutStage statut,
        boolean clos,
        EtudiantDto etudiant,
        EntrepriseDto entreprise,
        EnseignantDto encadrant) {

    public static StageDto depuis(Stage s) {
        return new StageDto(
                s.getId(),
                s.getSujet(),
                s.getDescription(),
                s.getDateDebut(),
                s.getDateFin(),
                s.getStatut(),
                s.estClos(),
                EtudiantDto.depuis(s.getEtudiant()),
                EntrepriseDto.depuis(s.getEntreprise()),
                s.getEncadrant() != null ? EnseignantDto.depuis(s.getEncadrant()) : null);
    }
}
