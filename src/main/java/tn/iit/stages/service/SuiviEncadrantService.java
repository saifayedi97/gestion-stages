package tn.iit.stages.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.Etape;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutEtape;
import tn.iit.stages.repository.EtapeRepository;
import tn.iit.stages.repository.ObservationRepository;
import tn.iit.stages.repository.ReunionRepository;

/** Actions de l'enseignant sur les stages qu'il encadre : étapes, réunions et observations. */
@Service
@Transactional(readOnly = true)
public class SuiviEncadrantService {

    private final StageService stageService;
    private final EtapeRepository etapeRepository;
    private final ReunionRepository reunionRepository;
    private final ObservationRepository observationRepository;

    public SuiviEncadrantService(StageService stageService, EtapeRepository etapeRepository,
            ReunionRepository reunionRepository, ObservationRepository observationRepository) {
        this.stageService = stageService;
        this.etapeRepository = etapeRepository;
        this.reunionRepository = reunionRepository;
        this.observationRepository = observationRepository;
    }

    public List<Etape> listerEtapes(Long stageId) {
        return etapeRepository.findByStageIdOrderByOrdreAsc(stageId);
    }

    public List<Reunion> listerReunions(Long stageId) {
        return reunionRepository.findByStageIdOrderByDateHeureDesc(stageId);
    }

    public List<Observation> listerObservations(Long stageId) {
        return observationRepository.findByStageIdOrderByDateCreationDesc(stageId);
    }

    @Transactional
    public Etape ajouterEtape(Long stageId, Long enseignantId, Etape etape) {
        etape.setStage(trouverStageEncadre(stageId, enseignantId));
        return etapeRepository.save(etape);
    }

    @Transactional
    public Etape validerEtape(Long stageId, Long etapeId, Long enseignantId) {
        Etape etape = etapeRepository.findById(etapeId)
                .filter(e -> e.getStage().getId().equals(stageId))
                .orElseThrow(() -> new RessourceIntrouvableException("Étape", etapeId));
        trouverStageEncadre(stageId, enseignantId);
        if (etape.getStatut() == StatutEtape.VALIDEE) {
            throw new RegleMetierException("Cette étape est déjà validée");
        }
        etape.setStatut(StatutEtape.VALIDEE);
        etape.setDateValidation(LocalDate.now());
        return etape;
    }

    @Transactional
    public Reunion planifierReunion(Long stageId, Long enseignantId, Reunion reunion) {
        reunion.setStage(trouverStageEncadre(stageId, enseignantId));
        return reunionRepository.save(reunion);
    }

    @Transactional
    public Reunion modifierReunion(Long stageId, Long reunionId, Long enseignantId, Reunion modifiee) {
        Reunion reunion = trouverReunion(stageId, reunionId, enseignantId);
        reunion.setDateHeure(modifiee.getDateHeure());
        reunion.setLieu(modifiee.getLieu());
        reunion.setOrdreDuJour(modifiee.getOrdreDuJour());
        reunion.setCompteRendu(modifiee.getCompteRendu());
        return reunion;
    }

    @Transactional
    public void supprimerReunion(Long stageId, Long reunionId, Long enseignantId) {
        reunionRepository.delete(trouverReunion(stageId, reunionId, enseignantId));
    }

    @Transactional
    public Observation ajouterObservation(Long stageId, Long enseignantId, Observation observation) {
        observation.setStage(trouverStageEncadre(stageId, enseignantId));
        observation.setDateCreation(LocalDateTime.now());
        return observationRepository.save(observation);
    }

    private Reunion trouverReunion(Long stageId, Long reunionId, Long enseignantId) {
        Reunion reunion = reunionRepository.findById(reunionId)
                .filter(r -> r.getStage().getId().equals(stageId))
                .orElseThrow(() -> new RessourceIntrouvableException("Réunion", reunionId));
        trouverStageEncadre(stageId, enseignantId);
        return reunion;
    }

    /** Garantit que le stage est ouvert et que l'enseignant en est bien l'encadrant. */
    private Stage trouverStageEncadre(Long stageId, Long enseignantId) {
        Stage stage = stageService.trouver(stageId);
        if (stage.getEncadrant() == null || !stage.getEncadrant().getId().equals(enseignantId)) {
            throw new RegleMetierException("Cet enseignant n'encadre pas ce stage");
        }
        if (stage.estClos()) {
            throw new RegleMetierException("Le suivi d'un stage terminé ou annulé est clos");
        }
        return stage;
    }
}
