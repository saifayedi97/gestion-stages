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
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.service.EntrepriseService;

/** Gestion SSR des entreprises d'accueil (espace administrateur). */
@Controller
@RequestMapping("/admin/entreprises")
public class EntrepriseMvcController {

    private final EntrepriseService entrepriseService;

    public EntrepriseMvcController(EntrepriseService entrepriseService) {
        this.entrepriseService = entrepriseService;
    }

    /** Seuls les champs du formulaire sont liés : le statut ou les relations ne viennent jamais de la requête. */
    @InitBinder("entreprise")
    void limiterChampsEntreprise(WebDataBinder binder) {
        binder.setAllowedFields("raisonSociale", "secteur", "ville", "adresse", "email", "telephone");
    }

    @GetMapping
    public String lister(Model model) {
        model.addAttribute("entreprises", entrepriseService.lister());
        return "admin/entreprises/liste";
    }

    @GetMapping("/nouveau")
    public String formulaireCreation(Model model) {
        model.addAttribute("entreprise", new Entreprise());
        model.addAttribute("edition", false);
        return "admin/entreprises/formulaire";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("entreprise") Entreprise entreprise,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            model.addAttribute("edition", false);
            return "admin/entreprises/formulaire";
        }
        try {
            entrepriseService.creer(entreprise);
            flash.addFlashAttribute("succes", "Entreprise créée avec succès.");
            return "redirect:/admin/entreprises";
        } catch (RegleMetierException ex) {
            model.addAttribute("erreur", ex.getMessage());
            model.addAttribute("edition", false);
            return "admin/entreprises/formulaire";
        }
    }

    @GetMapping("/{id}/modifier")
    public String formulaireModification(@PathVariable Long id, Model model) {
        model.addAttribute("entreprise", entrepriseService.trouver(id));
        model.addAttribute("entrepriseId", id);
        model.addAttribute("edition", true);
        return "admin/entreprises/formulaire";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id,
            @Valid @ModelAttribute("entreprise") Entreprise entreprise,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            model.addAttribute("entrepriseId", id);
            model.addAttribute("edition", true);
            return "admin/entreprises/formulaire";
        }
        try {
            entrepriseService.modifier(id, entreprise);
            flash.addFlashAttribute("succes", "Entreprise mise à jour avec succès.");
            return "redirect:/admin/entreprises";
        } catch (RegleMetierException ex) {
            model.addAttribute("erreur", ex.getMessage());
            model.addAttribute("entrepriseId", id);
            model.addAttribute("edition", true);
            return "admin/entreprises/formulaire";
        }
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        try {
            entrepriseService.supprimer(id);
            flash.addFlashAttribute("succes", "Entreprise supprimée.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/entreprises";
    }
}
