package tn.iit.stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import tn.iit.stages.model.Entreprise;

public record EntrepriseRequest(
        @NotBlank(message = "La raison sociale est obligatoire") String raisonSociale,
        @NotBlank(message = "Le secteur d'activité est obligatoire") String secteur,
        @NotBlank(message = "La ville est obligatoire") String ville,
        String adresse,
        @Email(message = "L'email n'est pas valide") String email,
        String telephone) {

    public Entreprise versEntite() {
        Entreprise ent = new Entreprise(raisonSociale, secteur, ville);
        ent.setAdresse(adresse);
        ent.setEmail(email);
        ent.setTelephone(telephone);
        return ent;
    }
}
