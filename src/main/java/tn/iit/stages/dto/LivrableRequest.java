package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;
import tn.iit.stages.model.Livrable;

public record LivrableRequest(
        @NotNull(message = "L'identifiant de l'étudiant est obligatoire") Long etudiantId,
        @NotBlank(message = "Le titre est obligatoire") String titre,
        @NotBlank(message = "Le lien est obligatoire")
        @URL(message = "Le lien n'est pas une URL valide")
        @Size(max = 500)
        String lien,
        @Size(max = 500) String description) {

    public Livrable versEntite() {
        Livrable l = new Livrable(titre, lien);
        l.setDescription(description);
        return l;
    }
}
