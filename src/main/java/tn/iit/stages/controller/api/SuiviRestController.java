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
import tn.iit.stages.dto.AvancementDto;
import tn.iit.stages.dto.AvancementRequest;
import tn.iit.stages.dto.EtapeDto;
import tn.iit.stages.dto.EtapeRequest;
import tn.iit.stages.dto.LivrableDto;
import tn.iit.stages.dto.LivrableRequest;
import tn.iit.stages.dto.ObservationDto;
import tn.iit.stages.dto.ObservationRequest;
import tn.iit.stages.dto.ReunionDto;
import tn.iit.stages.dto.ReunionRequest;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviEncadrantService;
import tn.iit.stages.service.SuiviEtudiantService;

/** API REST pour le suivi d'un stage (étapes, réunions, observations, avancements, livrables). */
@RestController
@RequestMapping("/api/stages/{stageId}")
public class SuiviRestController {

    private final StageService stageService;
    private final SuiviEncadrantService suiviEncadrantService;
    private final SuiviEtudiantService suiviEtudiantService;

    public SuiviRestController(StageService stageService, SuiviEncadrantService suiviEncadrantService,
            SuiviEtudiantService suiviEtudiantService) {
        this.stageService = stageService;
        this.suiviEncadrantService = suiviEncadrantService;
        this.suiviEtudiantService = suiviEtudiantService;
    }

    // --- Étapes ---

    @GetMapping("/etapes")
    public List<EtapeDto> listerEtapes(@PathVariable Long stageId) {
        stageService.trouver(stageId);
        return suiviEncadrantService.listerEtapes(stageId).stream().map(EtapeDto::depuis).toList();
    }

    @PostMapping("/etapes")
    @ResponseStatus(HttpStatus.CREATED)
    public EtapeDto ajouterEtape(@PathVariable Long stageId, @Valid @RequestBody EtapeRequest request) {
        return EtapeDto.depuis(
                suiviEncadrantService.ajouterEtape(stageId, request.enseignantId(), request.versEntite()));
    }

    @PostMapping("/etapes/{etapeId}/valider")
    public EtapeDto validerEtape(@PathVariable Long stageId, @PathVariable Long etapeId,
            @RequestParam Long enseignantId) {
        stageService.trouver(stageId);
        return EtapeDto.depuis(suiviEncadrantService.validerEtape(stageId, etapeId, enseignantId));
    }

    // --- Réunions ---

    @GetMapping("/reunions")
    public List<ReunionDto> listerReunions(@PathVariable Long stageId) {
        stageService.trouver(stageId);
        return suiviEncadrantService.listerReunions(stageId).stream().map(ReunionDto::depuis).toList();
    }

    @PostMapping("/reunions")
    @ResponseStatus(HttpStatus.CREATED)
    public ReunionDto planifierReunion(@PathVariable Long stageId, @Valid @RequestBody ReunionRequest request) {
        return ReunionDto.depuis(
                suiviEncadrantService.planifierReunion(stageId, request.enseignantId(), request.versEntite()));
    }

    @PutMapping("/reunions/{reunionId}")
    public ReunionDto modifierReunion(@PathVariable Long stageId, @PathVariable Long reunionId,
            @Valid @RequestBody ReunionRequest request) {
        stageService.trouver(stageId);
        return ReunionDto.depuis(
                suiviEncadrantService.modifierReunion(stageId, reunionId, request.enseignantId(), request.versEntite()));
    }

    @DeleteMapping("/reunions/{reunionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerReunion(@PathVariable Long stageId, @PathVariable Long reunionId,
            @RequestParam Long enseignantId) {
        stageService.trouver(stageId);
        suiviEncadrantService.supprimerReunion(stageId, reunionId, enseignantId);
    }

    // --- Observations ---

    @GetMapping("/observations")
    public List<ObservationDto> listerObservations(@PathVariable Long stageId) {
        stageService.trouver(stageId);
        return suiviEncadrantService.listerObservations(stageId).stream().map(ObservationDto::depuis).toList();
    }

    @PostMapping("/observations")
    @ResponseStatus(HttpStatus.CREATED)
    public ObservationDto ajouterObservation(@PathVariable Long stageId, @Valid @RequestBody ObservationRequest request) {
        return ObservationDto.depuis(
                suiviEncadrantService.ajouterObservation(stageId, request.enseignantId(), request.versEntite()));
    }

    // --- Avancements ---

    @GetMapping("/avancements")
    public List<AvancementDto> listerAvancements(@PathVariable Long stageId) {
        stageService.trouver(stageId);
        return suiviEtudiantService.listerAvancements(stageId).stream().map(AvancementDto::depuis).toList();
    }

    @PostMapping("/avancements")
    @ResponseStatus(HttpStatus.CREATED)
    public AvancementDto declarerAvancement(@PathVariable Long stageId, @Valid @RequestBody AvancementRequest request) {
        return AvancementDto.depuis(
                suiviEtudiantService.declarerAvancement(stageId, request.etudiantId(), request.versEntite()));
    }

    // --- Livrables ---

    @GetMapping("/livrables")
    public List<LivrableDto> listerLivrables(@PathVariable Long stageId) {
        stageService.trouver(stageId);
        return suiviEtudiantService.listerLivrables(stageId).stream().map(LivrableDto::depuis).toList();
    }

    @PostMapping("/livrables")
    @ResponseStatus(HttpStatus.CREATED)
    public LivrableDto deposerLivrable(@PathVariable Long stageId, @Valid @RequestBody LivrableRequest request) {
        return LivrableDto.depuis(
                suiviEtudiantService.deposerLivrable(stageId, request.etudiantId(), request.versEntite()));
    }
}
