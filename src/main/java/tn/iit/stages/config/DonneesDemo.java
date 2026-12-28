package tn.iit.stages.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.model.Avancement;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.model.Etape;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Livrable;
import tn.iit.stages.model.Observation;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.TypeObservation;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EntrepriseService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviEncadrantService;
import tn.iit.stages.service.SuiviEtudiantService;

/** Insère un petit jeu de données fictif au premier démarrage, avec le profil « demo ». */
@Component
@Profile("demo")
public class DonneesDemo implements CommandLineRunner {

    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final EntrepriseService entrepriseService;
    private final StageService stageService;
    private final SuiviEncadrantService suiviEncadrantService;
    private final SuiviEtudiantService suiviEtudiantService;

    public DonneesDemo(EtudiantService etudiantService, EnseignantService enseignantService,
            EntrepriseService entrepriseService, StageService stageService,
            SuiviEncadrantService suiviEncadrantService, SuiviEtudiantService suiviEtudiantService) {
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.entrepriseService = entrepriseService;
        this.stageService = stageService;
        this.suiviEncadrantService = suiviEncadrantService;
        this.suiviEtudiantService = suiviEtudiantService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!etudiantService.lister().isEmpty()) {
            return;
        }
        Etudiant amine = etudiantService.creer(
                new Etudiant("Trabelsi", "Amine", "amine.trabelsi@example.com", "ETU-001", "Génie logiciel", "3e année"));
        Etudiant salma = etudiantService.creer(
                new Etudiant("Gharbi", "Salma", "salma.gharbi@example.com", "ETU-002", "Génie logiciel", "3e année"));
        Enseignant encadrant = enseignantService.creer(
                new Enseignant("Mansour", "Leila", "leila.mansour@example.com", "Informatique", "Architecture logicielle"));
        Entreprise entreprise = entrepriseService.creer(new Entreprise("Exemple Tech", "Logiciel", "Sfax"));

        LocalDate aujourdHui = LocalDate.now();
        Stage enCours = stageService.creer(
                new Stage("Application de suivi des interventions", aujourdHui.minusMonths(1), aujourdHui.plusMonths(3)),
                amine.getId(), entreprise.getId());
        stageService.affecterEncadrant(enCours.getId(), encadrant.getId());
        stageService.demarrer(enCours.getId());
        stageService.creer(
                new Stage("Tableau de bord décisionnel", aujourdHui.plusMonths(1), aujourdHui.plusMonths(5)),
                salma.getId(), entreprise.getId());

        ajouterSuivi(enCours.getId(), encadrant.getId(), amine.getId());
    }

    private void ajouterSuivi(Long stageId, Long enseignantId, Long etudiantId) {
        LocalDate aujourdHui = LocalDate.now();
        Etape analyse = suiviEncadrantService.ajouterEtape(stageId, enseignantId,
                new Etape("Analyse des besoins", 1, aujourdHui.minusWeeks(1)));
        suiviEncadrantService.validerEtape(stageId, analyse.getId(), enseignantId);
        suiviEncadrantService.ajouterEtape(stageId, enseignantId,
                new Etape("Conception", 2, aujourdHui.plusWeeks(2)));
        suiviEncadrantService.planifierReunion(stageId, enseignantId,
                new Reunion(LocalDateTime.now().plusDays(3), "Salle B12", "Revue de la conception"));
        suiviEncadrantService.ajouterObservation(stageId, enseignantId,
                new Observation(TypeObservation.RECOMMANDATION, "Ajouter un diagramme de séquence au rapport"));
        suiviEtudiantService.declarerAvancement(stageId, etudiantId,
                new Avancement(30, "Cahier des charges validé, conception en cours"));
        suiviEtudiantService.deposerLivrable(stageId, etudiantId,
                new Livrable("Cahier des charges", "https://example.com/cahier-des-charges.pdf"));
    }
}
