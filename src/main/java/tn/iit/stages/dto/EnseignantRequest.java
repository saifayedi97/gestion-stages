package tn.iit.stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.iit.stages.model.Enseignant;

public record EnseignantRequest(
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 80) String nom,
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 80) String prenom,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "L'email n'est pas valide") String email,
        @NotBlank(message = "Le département est obligatoire") String departement,
        String specialite) {

    public Enseignant versEntite() {
        return new Enseignant(nom, prenom, email, departement, specialite);
    }
}
