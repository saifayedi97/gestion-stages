package tn.iit.stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.iit.stages.model.Etudiant;

public record EtudiantRequest(
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 80) String nom,
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 80) String prenom,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "L'email n'est pas valide") String email,
        @NotBlank(message = "Le matricule est obligatoire") String matricule,
        @NotBlank(message = "La filière est obligatoire") String filiere,
        @NotBlank(message = "Le niveau est obligatoire") String niveau) {

    public Etudiant versEntite() {
        return new Etudiant(nom, prenom, email, matricule, filiere, niveau);
    }
}
