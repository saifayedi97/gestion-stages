package tn.iit.stages.dto;

import tn.iit.stages.model.Etudiant;

public record EtudiantDto(
        Long id,
        String nom,
        String prenom,
        String nomComplet,
        String email,
        String matricule,
        String filiere,
        String niveau) {

    public static EtudiantDto depuis(Etudiant e) {
        return new EtudiantDto(
                e.getId(), e.getNom(), e.getPrenom(), e.getNomComplet(),
                e.getEmail(), e.getMatricule(), e.getFiliere(), e.getNiveau());
    }
}
