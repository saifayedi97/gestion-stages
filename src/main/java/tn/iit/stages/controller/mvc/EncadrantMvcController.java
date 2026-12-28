package tn.iit.stages.controller.mvc;

import jakarta.validation.Valid;
import java.util.List;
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
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Etape;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.TypeObservation;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviEncadrantService;
import tn.iit.stages.service.SuiviEtudiantService;

/** Espace SSR de l'enseignant encadrant : stages encadrés, étapes, réunions et observations. */
@Controller
@RequestMapping("/encadrant")
public class EncadrantMvcController {

    private final EnseignantService enseignantService;
    private final StageService stageService;
    private final SuiviEncadrantService suiviEncadrantService;
    private final SuiviEtudiantService suiviEtudiantService;

    public EncadrantMvcController(EnseignantService enseignantService, StageService stageService,
            SuiviEncadrantService suiviEncadrantService, SuiviEtudiantService suiviEtudiantService) {
        this.enseignantService = enseignantService;
        this.stageService = stageService;
        this.suiviEncadrantService = suiviEncadrantService;
        this.suiviEtudiantService = suiviEtudiantService;
    }

    /** Seuls les champs du formulaire sont liés : le statut ou les relations ne viennent jamais de la requête. */
    @InitBinder("nouvelleEtape")
    void limiterChampsNouvelleEtape(WebDataBinder binder) {
        binder.setAllowedFields("titre", "ordre", "dateLimite");
    }

    @InitBinder("nouvelleReunion")
    void limiterChampsNouvelleReunion(WebDataBinder binder) {
        binder.setAllowedFields("dateHeure", "lieu", "ordreDuJour");
    }

    @InitBinder("reunion")
    void limiterChampsReunion(WebDataBinder binder) {
        binder.setAllowedFields("dateHeure", "lieu", "ordreDuJour", "compteRendu");
    }

    @InitBinder("nouvelleObservation")
    void limiterChampsNouvelleObservation(WebDataBinder binder) {
        binder.setAllowedFields("type", "contenu");
    }

    @GetMapping
    public String index(@RequestParam(required = false) Long enseignantId, Model model) {
        List<Enseignant> enseignants = enseignantService.lister();
        model.addAttribute("enseignants", enseignants);

        Enseignant selectionne = null;
        if (enseignantId != null) {
            selectionne = enseignantService.trouver(enseignantId);
        } else if (!enseignants.isEmpty()) {
            selectionne = enseignants.get(0);
        }

        model.addAttribute("enseignantSelectionne", selectionne);
        model.addAttribute("stages",
                selectionne != null ? stageService.listerParEncadrant(selectionne.getId()) : List.of());
        return "encadrant/index";
    }

    @GetMapping("/stages/{stageId}")
    public String detailStage(@PathVariable Long stageId,
            @RequestParam(required = false) Long enseignantId, Model model) {
        Stage stage = stageService.trouver(stageId);
        Long idEncadrant = enseignantId != null ? enseignantId
                : (stage.getEncadrant() != null ? stage.getEncadrant().getId() : null);

        remplirModeleStage(model, stage, idEncadrant);
        model.addAttribute("nouvelleEtape", etapeSuivante(stage.getId()));
        model.addAttribute("nouvelleReunion", new Reunion());
        model.addAttribute("nouvelleObservation", new Observation());
        return "encadrant/stage";
    }

    @PostMapping("/stages/{stageId}/etapes")
    public String ajouterEtape(@PathVariable Long stageId,
            @RequestParam Long enseignantId,
            @Valid @ModelAttribute("nouvelleEtape") Etape etape,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            remplirModeleStage(model, stageService.trouver(stageId), enseignantId);
            model.addAttribute("nouvelleReunion", new Reunion());
            model.addAttribute("nouvelleObservation", new Observation());
            return "encadrant/stage";
        }
        try {
            suiviEncadrantService.ajouterEtape(stageId, enseignantId, etape);
            flash.addFlashAttribute("succes", "Étape ajoutée.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/encadrant/stages/" + stageId + "?enseignantId=" + enseignantId;
    }

    @PostMapping("/stages/{stageId}/etapes/{etapeId}/valider")
    public String validerEtape(@PathVariable Long stageId,
            @PathVariable Long etapeId,
            @RequestParam Long enseignantId,
            RedirectAttributes flash) {
        try {
            suiviEncadrantService.validerEtape(stageId, etapeId, enseignantId);
            flash.addFlashAttribute("succes", "Étape validée.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/encadrant/stages/" + stageId + "?enseignantId=" + enseignantId;
    }

    @PostMapping("/stages/{stageId}/reunions")
    public String planifierReunion(@PathVariable Long stageId,
            @RequestParam Long enseignantId,
            @Valid @ModelAttribute("nouvelleReunion") Reunion reunion,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            remplirModeleStage(model, stageService.trouver(stageId), enseignantId);
            model.addAttribute("nouvelleEtape", etapeSuivante(stageId));
            model.addAttribute("nouvelleObservation", new Observation());
            return "encadrant/stage";
        }
        try {
            suiviEncadrantService.planifierReunion(stageId, enseignantId, reunion);
            flash.addFlashAttribute("succes", "Réunion planifiée.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/encadrant/stages/" + stageId + "?enseignantId=" + enseignantId;
    }

    @GetMapping("/stages/{stageId}/reunions/{reunionId}/modifier")
    public String formulaireReunion(@PathVariable Long stageId,
            @PathVariable Long reunionId,
            @RequestParam Long enseignantId, Model model) {
        Stage stage = stageService.trouver(stageId);
        Reunion reunion = suiviEncadrantService.listerReunions(stageId).stream()
                .filter(r -> r.getId().equals(reunionId))
                .findFirst()
                .orElseThrow(() -> new RessourceIntrouvableException("Réunion", reunionId));
        model.addAttribute("stage", stage);
        model.addAttribute("reunion", reunion);
        model.addAttribute("reunionId", reunionId);
        model.addAttribute("enseignantId", enseignantId);
        return "encadrant/reunion-formulaire";
    }

    @PostMapping("/stages/{stageId}/reunions/{reunionId}")
    public String modifierReunion(@PathVariable Long stageId,
            @PathVariable Long reunionId,
            @RequestParam Long enseignantId,
            @Valid @ModelAttribute("reunion") Reunion reunion,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            model.addAttribute("stage", stageService.trouver(stageId));
            model.addAttribute("reunionId", reunionId);
            model.addAttribute("enseignantId", enseignantId);
            return "encadrant/reunion-formulaire";
        }
        try {
            suiviEncadrantService.modifierReunion(stageId, reunionId, enseignantId, reunion);
            flash.addFlashAttribute("succes", "Réunion mise à jour.");
            return "redirect:/encadrant/stages/" + stageId + "?enseignantId=" + enseignantId;
        } catch (RegleMetierException ex) {
            model.addAttribute("erreur", ex.getMessage());
            model.addAttribute("stage", stageService.trouver(stageId));
            model.addAttribute("reunionId", reunionId);
            model.addAttribute("enseignantId", enseignantId);
            return "encadrant/reunion-formulaire";
        }
    }

    @PostMapping("/stages/{stageId}/reunions/{reunionId}/supprimer")
    public String supprimerReunion(@PathVariable Long stageId,
            @PathVariable Long reunionId,
            @RequestParam Long enseignantId,
            RedirectAttributes flash) {
        try {
            suiviEncadrantService.supprimerReunion(stageId, reunionId, enseignantId);
            flash.addFlashAttribute("succes", "Réunion supprimée.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/encadrant/stages/" + stageId + "?enseignantId=" + enseignantId;
    }

    @PostMapping("/stages/{stageId}/observations")
    public String ajouterObservation(@PathVariable Long stageId,
            @RequestParam Long enseignantId,
            @Valid @ModelAttribute("nouvelleObservation") Observation observation,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            remplirModeleStage(model, stageService.trouver(stageId), enseignantId);
            model.addAttribute("nouvelleEtape", etapeSuivante(stageId));
            model.addAttribute("nouvelleReunion", new Reunion());
            return "encadrant/stage";
        }
        try {
            suiviEncadrantService.ajouterObservation(stageId, enseignantId, observation);
            flash.addFlashAttribute("succes", "Observation ajoutée.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/encadrant/stages/" + stageId + "?enseignantId=" + enseignantId;
    }

    /** Prépare le formulaire d'étape avec le prochain numéro d'ordre. */
    private Etape etapeSuivante(Long stageId) {
        Etape etape = new Etape();
        etape.setOrdre(suiviEncadrantService.listerEtapes(stageId).size() + 1);
        return etape;
    }

    private void remplirModeleStage(Model model, Stage stage, Long enseignantId) {
        model.addAttribute("stage", stage);
        model.addAttribute("enseignantId", enseignantId);
        model.addAttribute("enseignants", enseignantService.lister());
        model.addAttribute("typesObservation", TypeObservation.values());
        model.addAttribute("etapes", suiviEncadrantService.listerEtapes(stage.getId()));
        model.addAttribute("reunions", suiviEncadrantService.listerReunions(stage.getId()));
        model.addAttribute("observations", suiviEncadrantService.listerObservations(stage.getId()));
        model.addAttribute("avancements", suiviEtudiantService.listerAvancements(stage.getId()));
        model.addAttribute("livrables", suiviEtudiantService.listerLivrables(stage.getId()));
    }
}
