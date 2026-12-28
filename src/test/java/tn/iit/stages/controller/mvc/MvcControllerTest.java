package tn.iit.stages.controller.mvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.JeuDeTest;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.model.Etape;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Stage;
import tn.iit.stages.model.StatutEtape;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EntrepriseService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviEncadrantService;

/** Tests MockMvc des contrôleurs MVC et du rendu Thymeleaf (partie SSR). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class MvcControllerTest {

    @Autowired
    private MockMvc mockMvc;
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

    private Etudiant etudiant;
    private Enseignant enseignant;
    private Entreprise entreprise;
    private Stage stage;

    @BeforeEach
    void preparer() {
        etudiant = etudiantService.creer(JeuDeTest.etudiant("MVC-01"));
        enseignant = enseignantService.creer(JeuDeTest.enseignant("mvc.prof"));
        entreprise = entrepriseService.creer(JeuDeTest.entreprise());
        stage = stageService.creer(JeuDeTest.stage(), etudiant.getId(), entreprise.getId());
    }

    @Test
    void accueilAfficheTableauDeBordEtStatistiques() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(content().string(containsString("Plateforme de gestion des stages")))
                .andExpect(content().string(containsString(stage.getSujet())));
    }

    @Test
    void creationEtudiantValideRedirigeVersLaListe() throws Exception {
        mockMvc.perform(post("/admin/etudiants")
                        .param("nom", "Kotti")
                        .param("prenom", "Mokhtar")
                        .param("email", "mokhtar.test@example.com")
                        .param("matricule", "ETU-900")
                        .param("filiere", "Génie logiciel")
                        .param("niveau", "3e année"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/etudiants"))
                .andExpect(flash().attributeExists("succes"));
    }

    @Test
    void creationEtudiantInvalideReafficheLeFormulaireAvecErreurs() throws Exception {
        mockMvc.perform(post("/admin/etudiants")
                        .param("nom", "")
                        .param("prenom", "Mokhtar")
                        .param("email", "email-invalide")
                        .param("matricule", "")
                        .param("filiere", "GL")
                        .param("niveau", "3e"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/etudiants/formulaire"))
                .andExpect(model().attributeHasFieldErrors("etudiant", "nom", "email", "matricule"));
    }

    @Test
    void stageIntrouvableRenvoie404() throws Exception {
        mockMvc.perform(get("/admin/stages/999999"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void demarrerStageSansEncadrantSignaleErreurMetier() throws Exception {
        mockMvc.perform(post("/admin/stages/" + stage.getId() + "/demarrer"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/stages/" + stage.getId()))
                .andExpect(flash().attributeExists("erreur"));
    }

    @Test
    void espaceEncadrantEtSuiviStageSontAccessibles() throws Exception {
        stageService.affecterEncadrant(stage.getId(), enseignant.getId());
        stageService.demarrer(stage.getId());

        mockMvc.perform(get("/encadrant").param("enseignantId", enseignant.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("encadrant/index"))
                .andExpect(content().string(containsString(stage.getSujet())));

        mockMvc.perform(get("/encadrant/stages/" + stage.getId())
                        .param("enseignantId", enseignant.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("encadrant/stage"));

        mockMvc.perform(post("/encadrant/stages/" + stage.getId() + "/etapes")
                        .param("enseignantId", enseignant.getId().toString())
                        .param("titre", "Cahier des charges")
                        .param("ordre", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("succes"));
    }

    @Test
    void espaceEtudiantPermetDeDeclarerUnAvancement() throws Exception {
        stageService.affecterEncadrant(stage.getId(), enseignant.getId());
        stageService.demarrer(stage.getId());

        mockMvc.perform(get("/etudiant/stages/" + stage.getId())
                        .param("etudiantId", etudiant.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("etudiant/stage"));

        mockMvc.perform(post("/etudiant/stages/" + stage.getId() + "/avancements")
                        .param("etudiantId", etudiant.getId().toString())
                        .param("pourcentage", "45")
                        .param("description", "Maquettes Thymeleaf terminées"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("succes"));
    }

    @Test
    void formulaireDeModificationReprendLesDatesDuStage() throws Exception {
        mockMvc.perform(get("/admin/stages/" + stage.getId() + "/modifier"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"2027-02-01\"")))
                .andExpect(content().string(containsString("value=\"2027-06-30\"")));
    }

    @Test
    void modificationSansEntrepriseReafficheLeFormulaire() throws Exception {
        mockMvc.perform(post("/admin/stages/" + stage.getId())
                        .param("sujet", "Nouveau sujet")
                        .param("dateDebut", "2027-02-01")
                        .param("dateFin", "2027-06-30")
                        .param("entrepriseId", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/stages/formulaire"))
                .andExpect(model().attributeExists("erreur"));
    }

    @Test
    void statutEnvoyeAvecUneNouvelleEtapeEstIgnore() throws Exception {
        stageService.affecterEncadrant(stage.getId(), enseignant.getId());

        mockMvc.perform(post("/encadrant/stages/" + stage.getId() + "/etapes")
                        .param("enseignantId", enseignant.getId().toString())
                        .param("titre", "Conception")
                        .param("ordre", "1")
                        .param("statut", "VALIDEE"))
                .andExpect(status().is3xxRedirection());

        assertThat(suiviEncadrantService.listerEtapes(stage.getId()))
                .extracting(Etape::getStatut).containsExactly(StatutEtape.A_FAIRE);
    }

    @Test
    void etapeDUnAutreStageRenvoie404() throws Exception {
        Stage autreStage = demarrerUnAutreStage("MVC-02");
        Etape etape = suiviEncadrantService.ajouterEtape(
                autreStage.getId(), enseignant.getId(), new Etape("Conception", 1, null));
        stageService.affecterEncadrant(stage.getId(), enseignant.getId());

        mockMvc.perform(post("/encadrant/stages/" + stage.getId() + "/etapes/" + etape.getId() + "/valider")
                        .param("enseignantId", enseignant.getId().toString()))
                .andExpect(status().isNotFound());
    }

    private Stage demarrerUnAutreStage(String matricule) {
        Etudiant autre = etudiantService.creer(JeuDeTest.etudiant(matricule));
        Stage autreStage = stageService.creer(JeuDeTest.stage(), autre.getId(), entreprise.getId());
        stageService.affecterEncadrant(autreStage.getId(), enseignant.getId());
        return stageService.demarrer(autreStage.getId());
    }
}
