package tn.iit.stages.dto;

import tn.iit.stages.model.Entreprise;

public record EntrepriseDto(
        Long id,
        String raisonSociale,
        String secteur,
        String ville,
        String adresse,
        String email,
        String telephone) {

    public static EntrepriseDto depuis(Entreprise e) {
        return new EntrepriseDto(
                e.getId(), e.getRaisonSociale(), e.getSecteur(),
                e.getVille(), e.getAdresse(), e.getEmail(), e.getTelephone());
    }
}
