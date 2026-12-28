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
import tn.iit.stages.model.Avancement;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.Stage;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviEncadrantService;
import tn.iit.stages.service.SuiviEtudiantService;

/** Espace SSR de l'étudiant stagiaire : consultation du stage, avancements et livrables. */
@Controller
@RequestMapping("/etudiant")
public class EtudiantEspaceMvcController {

    private final EtudiantService etudiantService;
    private final StageService stageService;
    private final SuiviEncadrantService suiviEncadrantService;
    private final SuiviEtudiantService suiviEtudiantService;

    public EtudiantEspaceMvcController(EtudiantService etudiantService, StageService stageService,
            SuiviEncadrantService suiviEncadrantService, SuiviEtudiantService suiviEtudiantService) {
        this.etudiantService = etudiantService;
        this.stageService = stageService;
        this.suiviEncadrantService = suiviEncadrantService;
        this.suiviEtudiantService = suiviEtudiantService;
    }

    /** Seuls les champs du formulaire sont liés : le statut ou les relations ne viennent jamais de la requête. */
    @InitBinder("nouvelAvancement")
    void limiterChampsNouvelAvancement(WebDataBinder binder) {
        binder.setAllowedFields("pourcentage", "description");
    }

    @InitBinder("nouveauLivrable")
    void limiterChampsNouveauLivrable(WebDataBinder binder) {
        binder.setAllowedFields("titre", "lien", "description");
    }

    @GetMapping
    public String index(@RequestParam(required = false) Long etudiantId, Model model) {
        List<Etudiant> etudiants = etudiantService.lister();
        model.addAttribute("etudiants", etudiants);

        Etudiant selectionne = null;
        if (etudiantId != null) {
            selectionne = etudiantService.trouver(etudiantId);
        } else if (!etudiants.isEmpty()) {
            selectionne = etudiants.get(0);
        }

        model.addAttribute("etudiantSelectionne", selectionne);
        model.addAttribute("stages",
                selectionne != null ? stageService.listerParEtudiant(selectionne.getId()) : List.of());
        return "etudiant/index";
    }

    @GetMapping("/stages/{stageId}")
    public String detailStage(@PathVariable Long stageId,
            @RequestParam(required = false) Long etudiantId, Model model) {
        Stage stage = stageService.trouver(stageId);
        Long idEtudiant = etudiantId != null ? etudiantId : stage.getEtudiant().getId();
        remplirModeleStage(model, stage, idEtudiant);
        model.addAttribute("nouvelAvancement", new Avancement());
        model.addAttribute("nouveauLivrable", new Livrable());
        return "etudiant/stage";
    }

    @PostMapping("/stages/{stageId}/avancements")
    public String declarerAvancement(@PathVariable Long stageId,
            @RequestParam Long etudiantId,
            @Valid @ModelAttribute("nouvelAvancement") Avancement avancement,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            remplirModeleStage(model, stageService.trouver(stageId), etudiantId);
            model.addAttribute("nouveauLivrable", new Livrable());
            return "etudiant/stage";
        }
        try {
            suiviEtudiantService.declarerAvancement(stageId, etudiantId, avancement);
            flash.addFlashAttribute("succes", "Avancement déclaré.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/etudiant/stages/" + stageId + "?etudiantId=" + etudiantId;
    }

    @PostMapping("/stages/{stageId}/livrables")
    public String deposerLivrable(@PathVariable Long stageId,
            @RequestParam Long etudiantId,
            @Valid @ModelAttribute("nouveauLivrable") Livrable livrable,
            BindingResult resultat, Model model, RedirectAttributes flash) {
        if (resultat.hasErrors()) {
            remplirModeleStage(model, stageService.trouver(stageId), etudiantId);
            model.addAttribute("nouvelAvancement", new Avancement());
            return "etudiant/stage";
        }
        try {
            suiviEtudiantService.deposerLivrable(stageId, etudiantId, livrable);
            flash.addFlashAttribute("succes", "Livrable déposé.");
        } catch (RegleMetierException ex) {
            flash.addFlashAttribute("erreur", ex.getMessage());
        }
        return "redirect:/etudiant/stages/" + stageId + "?etudiantId=" + etudiantId;
    }

    private void remplirModeleStage(Model model, Stage stage, Long etudiantId) {
        model.addAttribute("stage", stage);
        model.addAttribute("etudiantId", etudiantId);
        model.addAttribute("etudiants", etudiantService.lister());
        model.addAttribute("etapes", suiviEncadrantService.listerEtapes(stage.getId()));
        model.addAttribute("reunions", suiviEncadrantService.listerReunions(stage.getId()));
        model.addAttribute("observations", suiviEncadrantService.listerObservations(stage.getId()));
        model.addAttribute("avancements", suiviEtudiantService.listerAvancements(stage.getId()));
        model.addAttribute("livrables", suiviEtudiantService.listerLivrables(stage.getId()));
    }
}
