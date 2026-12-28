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
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.service.EtudiantService;

/** Gestion SSR des étudiants (espace administrateur). */
@Controller
@RequestMapping("/admin/etudiants")
public class EtudiantMvcController {

    private final EtudiantService etudiantService;

    public EtudiantMvcController(EtudiantService etudiantService) {
        this.etudiantService = etudiantService;
    }

    /** Seuls les champs du formulaire sont liés : le statut ou les relations ne viennent jamais de la requête. */
    @InitBinder("etudiant")
    void limiterChampsEtudiant(WebDataBinder binder) {
        binder.setAllowedFields("nom", "prenom", "email", "matricule", "filiere", "niveau");
    }

    @GetMapping
    public String lister(Model model) {
        model.addAttribute("etudiants", etudiantService.lister());
        return "admin/etudiants/liste";
    }

    @GetMapping("/nouveau")
    public String formulaireCreation(Model model) {
        model.addAttribute("etudiant", new Etudiant());
        model.addAttribute("edition", false);
        return "admin/etudiants/formulaire";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("etudiant") Etudiant etudiant,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            model.addAttribute("edition", false);
            return "admin/etudiants/formulaire";
        }
        try {
            etudiantService.creer(etudiant);
            flash.addFlashAttribute("succes", "Étudiant créé avec succès.");
            return "redirect:/admin/etudiants";
        } catch (RegleMetierException ex) {
            model.addAttribute("erreur", ex.getMessage());
            model.addAttribute("edition", false);
            return "admin/etudiants/formulaire";
        }
    }

    @GetMapping("/{id}/modifier")
    public String formulaireModification(@PathVariable Long id, Model model) {
        model.addAttribute("etudiant", etudiantService.trouver(id));
        model.addAttribute("etudiantId", id);
        model.addAttribute("edition", true);
        return "admin/etudiants/formulaire";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id,
            @Valid @ModelAttribute("etudiant") Etudiant etudiant,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            model.addAttribute("etudiantId", id);
            model.addAttribute("edition", true);
            return "admin/etudiants/formulaire";
        }
        try {
            etudiantService.modifier(id, etudiant);
            flash.addFlashAttribute("succes", "Étudiant mis à jour avec succès.");
            return "redirect:/admin/etudiants";
        } catch (RegleMetierException ex) {
            model.addAttribute("erreur", ex.getMessage());
            model.addAttribute("etudiantId", id);
            model.addAttribute("edition", true);
            return "admin/etudiants/formulaire";
        }
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        try {
            etudiantService.supprimer(id);
            flash.addFlashAttribute("succes", "Étudiant supprimé.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/etudiants";
    }
}
