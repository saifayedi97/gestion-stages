package tn.iit.stages.controller.mvc;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.service.EnseignantService;

/** Gestion SSR des enseignants encadrants (espace administrateur). */
@Controller
@RequestMapping("/admin/enseignants")
public class EnseignantMvcController {

    private final EnseignantService enseignantService;

    public EnseignantMvcController(EnseignantService enseignantService) {
        this.enseignantService = enseignantService;
    }

    /** Seuls les champs du formulaire sont liés : le statut ou les relations ne viennent jamais de la requête. */
    @InitBinder("enseignant")
    void limiterChampsEnseignant(WebDataBinder binder) {
        binder.setAllowedFields("nom", "prenom", "email", "departement", "specialite");
    }

    @GetMapping
    public String lister(Model model) {
        model.addAttribute("enseignants", enseignantService.lister());
        return "admin/enseignants/liste";
    }

    @GetMapping("/nouveau")
    public String formulaireCreation(Model model) {
        model.addAttribute("enseignant", new Enseignant());
        model.addAttribute("edition", false);
        return "admin/enseignants/formulaire";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("enseignant") Enseignant enseignant,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            model.addAttribute("edition", false);
            return "admin/enseignants/formulaire";
        }
        try {
            enseignantService.creer(enseignant);
            flash.addFlashAttribute("succes", "Enseignant créé avec succès.");
            return "redirect:/admin/enseignants";
        } catch (RegleMetierException ex) {
            model.addAttribute("erreur", ex.getMessage());
            model.addAttribute("edition", false);
            return "admin/enseignants/formulaire";
        }
    }

    @GetMapping("/{id}/modifier")
    public String formulaireModification(@PathVariable Long id, Model model) {
        model.addAttribute("enseignant", enseignantService.trouver(id));
        model.addAttribute("enseignantId", id);
        model.addAttribute("edition", true);
        return "admin/enseignants/formulaire";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id,
            @Valid @ModelAttribute("enseignant") Enseignant enseignant,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            model.addAttribute("enseignantId", id);
            model.addAttribute("edition", true);
            return "admin/enseignants/formulaire";
        }
        try {
            enseignantService.modifier(id, enseignant);
            flash.addFlashAttribute("succes", "Enseignant mis à jour avec succès.");
            return "redirect:/admin/enseignants";
        } catch (RegleMetierException ex) {
            model.addAttribute("erreur", ex.getMessage());
            model.addAttribute("enseignantId", id);
            model.addAttribute("edition", true);
            return "admin/enseignants/formulaire";
        }
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        try {
            enseignantService.supprimer(id);
            flash.addFlashAttribute("succes", "Enseignant supprimé.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/enseignants";
    }
}
