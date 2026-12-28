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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.model.Stage;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EntrepriseService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviEncadrantService;
import tn.iit.stages.service.SuiviEtudiantService;

/** Gestion SSR des stages, affectations, cycle de vie et statistiques (administrateur). */
@Controller
@RequestMapping("/admin/stages")
public class StageMvcController {

    private final StageService stageService;
    private final EtudiantService etudiantService;
    private final EntrepriseService entrepriseService;
    private final EnseignantService enseignantService;
    private final SuiviEncadrantService suiviEncadrantService;
    private final SuiviEtudiantService suiviEtudiantService;

    public StageMvcController(StageService stageService, EtudiantService etudiantService,
            EntrepriseService entrepriseService, EnseignantService enseignantService,
            SuiviEncadrantService suiviEncadrantService, SuiviEtudiantService suiviEtudiantService) {
        this.stageService = stageService;
        this.etudiantService = etudiantService;
        this.entrepriseService = entrepriseService;
        this.enseignantService = enseignantService;
        this.suiviEncadrantService = suiviEncadrantService;
        this.suiviEtudiantService = suiviEtudiantService;
    }

    /** Seuls les champs du formulaire sont liés : le statut ou les relations ne viennent jamais de la requête. */
    @InitBinder("stage")
    void limiterChampsStage(WebDataBinder binder) {
        binder.setAllowedFields("sujet", "description", "dateDebut", "dateFin");
    }

    @GetMapping
    public String lister(Model model) {
        model.addAttribute("stages", stageService.lister());
        model.addAttribute("statistiques", stageService.calculerStatistiques());
        return "admin/stages/liste";
    }

    @GetMapping("/nouveau")
    public String formulaireCreation(Model model) {
        model.addAttribute("stage", new Stage());
        model.addAttribute("edition", false);
        chargerReferentiels(model);
        return "admin/stages/formulaire";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("stage") Stage stage,
            BindingResult resultat,
            @RequestParam(required = false) Long etudiantId,
            @RequestParam(required = false) Long entrepriseId,
            Model model, RedirectAttributes flash) {
        if (etudiantId == null || entrepriseId == null) {
            model.addAttribute("erreur", "L'étudiant et l'entreprise sont obligatoires.");
            model.addAttribute("edition", false);
            model.addAttribute("etudiantId", etudiantId);
            model.addAttribute("entrepriseId", entrepriseId);
            chargerReferentiels(model);
            return "admin/stages/formulaire";
        }
        if (resultat.hasErrors()) {
            model.addAttribute("edition", false);
            model.addAttribute("etudiantId", etudiantId);
            model.addAttribute("entrepriseId", entrepriseId);
            chargerReferentiels(model);
            return "admin/stages/formulaire";
        }
        try {
            Stage cree = stageService.creer(stage, etudiantId, entrepriseId);
            flash.addFlashAttribute("succes", "Stage créé avec succès.");
            return "redirect:/admin/stages/" + cree.getId();
        } catch (RegleMetierException ex) {
            model.addAttribute("erreur", ex.getMessage());
            model.addAttribute("edition", false);
            model.addAttribute("etudiantId", etudiantId);
            model.addAttribute("entrepriseId", entrepriseId);
            chargerReferentiels(model);
            return "admin/stages/formulaire";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Stage stage = stageService.trouver(id);
        model.addAttribute("stage", stage);
        model.addAttribute("enseignants", enseignantService.lister());
        model.addAttribute("etapes", suiviEncadrantService.listerEtapes(id));
        model.addAttribute("reunions", suiviEncadrantService.listerReunions(id));
        model.addAttribute("observations", suiviEncadrantService.listerObservations(id));
        model.addAttribute("avancements", suiviEtudiantService.listerAvancements(id));
        model.addAttribute("livrables", suiviEtudiantService.listerLivrables(id));
        return "admin/stages/detail";
    }

    @GetMapping("/{id}/modifier")
    public String formulaireModification(@PathVariable Long id, Model model) {
        Stage stage = stageService.trouver(id);
        model.addAttribute("stage", stage);
        model.addAttribute("stageId", id);
        model.addAttribute("entrepriseId", stage.getEntreprise().getId());
        model.addAttribute("edition", true);
        chargerReferentiels(model);
        return "admin/stages/formulaire";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id,
            @Valid @ModelAttribute("stage") Stage stage,
            BindingResult resultat,
            @RequestParam(required = false) Long entrepriseId,
            Model model, RedirectAttributes flash) {
        if (entrepriseId == null || resultat.hasErrors()) {
            if (entrepriseId == null) {
                model.addAttribute("erreur", "L'entreprise est obligatoire.");
            }
            model.addAttribute("stageId", id);
            model.addAttribute("entrepriseId", entrepriseId);
            model.addAttribute("edition", true);
            chargerReferentiels(model);
            return "admin/stages/formulaire";
        }
        try {
            stageService.modifier(id, stage, entrepriseId);
            flash.addFlashAttribute("succes", "Stage mis à jour avec succès.");
            return "redirect:/admin/stages/" + id;
        } catch (RegleMetierException ex) {
            model.addAttribute("erreur", ex.getMessage());
            model.addAttribute("stageId", id);
            model.addAttribute("entrepriseId", entrepriseId);
            model.addAttribute("edition", true);
            chargerReferentiels(model);
            return "admin/stages/formulaire";
        }
    }

    @PostMapping("/{id}/encadrant")
    public String affecterEncadrant(@PathVariable Long id,
            @RequestParam(required = false) Long enseignantId,
            RedirectAttributes flash) {
        if (enseignantId == null) {
            flash.addFlashAttribute("erreur", "Choisissez un encadrant.");
            return "redirect:/admin/stages/" + id;
        }
        try {
            stageService.affecterEncadrant(id, enseignantId);
            flash.addFlashAttribute("succes", "Encadrant affecté au stage.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/stages/" + id;
    }

    @PostMapping("/{id}/demarrer")
    public String demarrer(@PathVariable Long id, RedirectAttributes flash) {
        try {
            stageService.demarrer(id);
            flash.addFlashAttribute("succes", "Le stage a démarré.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/stages/" + id;
    }

    @PostMapping("/{id}/terminer")
    public String terminer(@PathVariable Long id, RedirectAttributes flash) {
        try {
            stageService.terminer(id);
            flash.addFlashAttribute("succes", "Le stage est maintenant terminé.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/stages/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id, RedirectAttributes flash) {
        try {
            stageService.annuler(id);
            flash.addFlashAttribute("succes", "Le stage a été annulé.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/admin/stages/" + id;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes flash) {
        stageService.supprimer(id);
        flash.addFlashAttribute("succes", "Stage supprimé.");
        return "redirect:/admin/stages";
    }

    private void chargerReferentiels(Model model) {
        model.addAttribute("etudiants", etudiantService.lister());
        model.addAttribute("entreprises", entrepriseService.lister());
    }
}
