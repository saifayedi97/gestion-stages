package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.JeuDeTest;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;
import tn.iit.stages.model.Avancement;
import tn.iit.stages.model.Etape;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutEtape;
import tn.iit.stages.model.StatutStage;

/** Tests des règles de gestion, services et base H2 réunis. Chaque test est annulé à la fin. */
@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class SuiviStageIntegrationTest {

    @Autowired
    private EtudiantService etudiantService;
    @Autowired
    private EnseignantService enseignantService;
    @Autowired
    private EntrepriseService entrepriseService;
    @Autowired
    private StageService stageService;
    @Autowired
    private SuiviEncadrantService suiviEncadrantService;
    @Autowired
    private SuiviEtudiantService suiviEtudiantService;

    private Long etudiantId;
    private Long encadrantId;
    private Long entrepriseId;
    private Long stageId;

    @BeforeEach
    void preparer() {
        etudiantId = etudiantService.creer(JeuDeTest.etudiant("E1")).getId();
        encadrantId = enseignantService.creer(JeuDeTest.enseignant("prof")).getId();
        entrepriseId = entrepriseService.creer(JeuDeTest.entreprise()).getId();
        stageId = stageService.creer(JeuDeTest.stage(), etudiantId, entrepriseId).getId();
    }

    @Test
    void parcoursCompletDUnStage() {
        demarrerLeStage();
        Etape etape = suiviEncadrantService.ajouterEtape(stageId, encadrantId, uneEtape());
        suiviEtudiantService.declarerAvancement(stageId, etudiantId, new Avancement(100, "Terminé"));
        suiviEncadrantService.validerEtape(stageId, etape.getId(), encadrantId);

        Stage termine = stageService.terminer(stageId);

        assertThat(termine.getStatut()).isEqualTo(StatutStage.TERMINE);
        assertThat(etape.getStatut()).isEqualTo(StatutEtape.VALIDEE);
        assertThat(etape.getDateValidation()).isNotNull();
        assertThat(suiviEtudiantService.listerAvancements(stageId)).hasSize(1);
    }

    @Test
    void unEtudiantNePeutPasAvoirDeuxStagesActifs() {
        assertRefus(() -> stageService.creer(JeuDeTest.stage(), etudiantId, entrepriseId), "déjà un stage");
    }

    @Test
    void laDateDeFinDoitSuivreLaDateDeDebut() {
        Stage incoherent = new Stage("Sujet", LocalDate.of(2027, 6, 1), LocalDate.of(2027, 2, 1));

        assertRefus(() -> stageService.creer(incoherent, etudiantId, entrepriseId), "date de fin");
    }

    @Test
    void unStageSansEncadrantNeDemarrePas() {
        assertRefus(() -> stageService.demarrer(stageId), "encadrant doit être affecté");
    }

    @Test
    void unStageNeSeTerminePasSiUneEtapeResteAFaire() {
        demarrerLeStage();
        suiviEncadrantService.ajouterEtape(stageId, encadrantId, uneEtape());

        assertRefus(() -> stageService.terminer(stageId), "étapes doivent être validées");
    }

    @Test
    void seulLEncadrantDuStagePeutPlanifierUneReunion() {
        demarrerLeStage();
        Long autreEnseignantId = enseignantService.creer(JeuDeTest.enseignant("autre")).getId();
        Reunion reunion = new Reunion(LocalDateTime.of(2027, 3, 1, 10, 0), "Salle B12", "Point d'avancement");

        assertRefus(() -> suiviEncadrantService.planifierReunion(stageId, autreEnseignantId, reunion),
                "n'encadre pas ce stage");
    }

    @Test
    void unEtudiantNeDeclareRienSurLeStageDUnAutre() {
        demarrerLeStage();
        Long autreEtudiantId = etudiantService.creer(JeuDeTest.etudiant("E2")).getId();

        assertRefus(() -> suiviEtudiantService.declarerAvancement(stageId, autreEtudiantId,
                new Avancement(10, "Début")), "n'appartient pas");
    }

    @Test
    void unStageAnnuleNEstPlusModifiable() {
        stageService.annuler(stageId);

        assertRefus(() -> stageService.affecterEncadrant(stageId, encadrantId), "ne peut plus être modifié");
    }

    @Test
    void unEtudiantAvecUnStageNEstPasSupprimable() {
        assertRefus(() -> etudiantService.supprimer(etudiantId), "qui a un stage");
    }

    @Test
    void deuxEtudiantsNePartagentPasLeMemeEmail() {
        Etudiant doublon = JeuDeTest.etudiant("E2");
        doublon.setEmail("E1@example.com");

        assertRefus(() -> etudiantService.creer(doublon), "email est déjà utilisé");
    }

    @Test
    void unIdentifiantInconnuEstSignale() {
        assertThatThrownBy(() -> stageService.trouver(-1L)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void lesStatistiquesContiennentTousLesStatuts() {
        StatistiquesStages statistiques = stageService.calculerStatistiques();

        assertThat(statistiques.total()).isEqualTo(1);
        assertThat(statistiques.sansEncadrant()).isEqualTo(1);
        assertThat(statistiques.parStatut())
                .hasSize(StatutStage.values().length)
                .containsEntry(StatutStage.PLANIFIE, 1L)
                .containsEntry(StatutStage.TERMINE, 0L);
    }

    private void demarrerLeStage() {
        stageService.affecterEncadrant(stageId, encadrantId);
        stageService.demarrer(stageId);
    }

    private Etape uneEtape() {
        return new Etape("Analyse", 1, LocalDate.of(2027, 3, 1));
    }

    private void assertRefus(Runnable action, String message) {
        assertThatThrownBy(action::run)
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining(message);
    }
}
