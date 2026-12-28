package tn.iit.stages.dto;

import tn.iit.stages.model.Enseignant;

public record EnseignantDto(
        Long id,
        String nom,
        String prenom,
        String nomComplet,
        String email,
        String departement,
        String specialite) {

    public static EnseignantDto depuis(Enseignant e) {
        return new EnseignantDto(
                e.getId(), e.getNom(), e.getPrenom(), e.getNomComplet(),
                e.getEmail(), e.getDepartement(), e.getSpecialite());
    }
}
