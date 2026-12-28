package tn.iit.stages.controller.mvc;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EntrepriseService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StageService;

/** Page d'accueil et tableau de bord synthétique de l'interface SSR. */
@Controller
public class AccueilController {

    private final StageService stageService;
    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final EntrepriseService entrepriseService;

    public AccueilController(StageService stageService, EtudiantService etudiantService,
            EnseignantService enseignantService, EntrepriseService entrepriseService) {
        this.stageService = stageService;
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.entrepriseService = entrepriseService;
    }

    @GetMapping("/")
    public String accueil(Model model) {
        model.addAttribute("statistiques", stageService.calculerStatistiques());
        model.addAttribute("nbEtudiants", etudiantService.lister().size());
        model.addAttribute("nbEnseignants", enseignantService.lister().size());
        model.addAttribute("nbEntreprises", entrepriseService.lister().size());
        model.addAttribute("stagesRecents", stageService.lister().stream().limit(5).toList());
        return "index";
    }
}
