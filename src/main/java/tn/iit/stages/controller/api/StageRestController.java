package tn.iit.stages.controller.api;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.AffecterEncadrantRequest;
import tn.iit.stages.dto.StageCreateRequest;
import tn.iit.stages.dto.StageDto;
import tn.iit.stages.dto.StageUpdateRequest;
import tn.iit.stages.model.Stage;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.StatistiquesStages;

/** API REST pour la gestion des stages, de leur cycle de vie et des statistiques. */
@RestController
@RequestMapping("/api/stages")
public class StageRestController {

    private final StageService stageService;

    public StageRestController(StageService stageService) {
        this.stageService = stageService;
    }

    @GetMapping
    public List<StageDto> lister(
            @RequestParam(required = false) Long encadrantId,
            @RequestParam(required = false) Long etudiantId) {
        List<Stage> stages;
        if (encadrantId != null) {
            stages = stageService.listerParEncadrant(encadrantId);
        } else if (etudiantId != null) {
            stages = stageService.listerParEtudiant(etudiantId);
        } else {
            stages = stageService.lister();
        }
        return stages.stream().map(StageDto::depuis).toList();
    }

    @GetMapping("/statistiques")
    public StatistiquesStages statistiques() {
        return stageService.calculerStatistiques();
    }

    @GetMapping("/{id}")
    public StageDto trouver(@PathVariable Long id) {
        return StageDto.depuis(stageService.trouver(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StageDto creer(@Valid @RequestBody StageCreateRequest request) {
        Stage stage = stageService.creer(request.versEntite(), request.etudiantId(), request.entrepriseId());
        return StageDto.depuis(stage);
    }

    @PutMapping("/{id}")
    public StageDto modifier(@PathVariable Long id, @Valid @RequestBody StageUpdateRequest request) {
        Stage stage = stageService.modifier(id, request.versEntite(), request.entrepriseId());
        return StageDto.depuis(stage);
    }

    @PutMapping("/{id}/encadrant")
    public StageDto affecterEncadrant(@PathVariable Long id, @Valid @RequestBody AffecterEncadrantRequest request) {
        return StageDto.depuis(stageService.affecterEncadrant(id, request.enseignantId()));
    }

    @PostMapping("/{id}/demarrer")
    public StageDto demarrer(@PathVariable Long id) {
        return StageDto.depuis(stageService.demarrer(id));
    }

    @PostMapping("/{id}/terminer")
    public StageDto terminer(@PathVariable Long id) {
        return StageDto.depuis(stageService.terminer(id));
    }

    @PostMapping("/{id}/annuler")
    public StageDto annuler(@PathVariable Long id) {
        return StageDto.depuis(stageService.annuler(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        stageService.supprimer(id);
    }
}
