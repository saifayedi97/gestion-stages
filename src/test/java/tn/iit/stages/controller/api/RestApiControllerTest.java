package tn.iit.stages.controller.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.JeuDeTest;
import tn.iit.stages.model.Enseignant;
import tn.iit.stages.model.Entreprise;
import tn.iit.stages.model.Etudiant;
import tn.iit.stages.model.Reunion;
import tn.iit.stages.model.Stage;
import tn.iit.stages.service.EnseignantService;
import tn.iit.stages.service.EntrepriseService;
import tn.iit.stages.service.EtudiantService;
import tn.iit.stages.service.StageService;
import tn.iit.stages.service.SuiviEncadrantService;

/** Tests d'intégration MockMvc de l'API REST et du point d'entrée CSR. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class RestApiControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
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
        etudiant = etudiantService.creer(JeuDeTest.etudiant("API-01"));
        enseignant = enseignantService.creer(JeuDeTest.enseignant("api.prof"));
        entreprise = entrepriseService.creer(JeuDeTest.entreprise());
        stage = stageService.creer(JeuDeTest.stage(), etudiant.getId(), entreprise.getId());
    }

    @Test
    void crudEtudiantEtValidation() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "nom", "Ben Ali",
                "prenom", "Youssef",
                "email", "youssef.api@example.com",
                "matricule", "ETU-API-99",
                "filiere", "Génie logiciel",
                "niveau", "3e année"));

        MvcResult created = mockMvc.perform(post("/api/etudiants")
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matricule", is("ETU-API-99")))
                .andExpect(jsonPath("$.nomComplet", is("Youssef Ben Ali")))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/etudiants/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("youssef.api@example.com")));

        // Doublon d'email -> 409 Conflict
        mockMvc.perform(post("/api/etudiants")
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        // Validation échouée -> 400 Bad Request
        String invalid = objectMapper.writeValueAsString(Map.of(
                "nom", "",
                "prenom", "Youssef",
                "email", "pas-un-email",
                "matricule", "",
                "filiere", "GL",
                "niveau", "3e"));
        mockMvc.perform(post("/api/etudiants")
                        .contentType(APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreursChamps.nom").exists())
                .andExpect(jsonPath("$.erreursChamps.email").exists());

        mockMvc.perform(delete("/api/etudiants/" + id))
                .andExpect(status().isNoContent());
    }

    @Test
    void ressourceIntrouvableRenvoie404Json() throws Exception {
        mockMvc.perform(get("/api/stages/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("999999")));
    }

    @Test
    void cycleDeVieStageEtStatistiques() throws Exception {
        // Démarrer sans encadrant -> 409
        mockMvc.perform(post("/api/stages/" + stage.getId() + "/demarrer"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        // Affecter encadrant
        mockMvc.perform(put("/api/stages/" + stage.getId() + "/encadrant")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("enseignantId", enseignant.getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.encadrant.id", is(enseignant.getId().intValue())));

        // Démarrer -> EN_COURS
        mockMvc.perform(post("/api/stages/" + stage.getId() + "/demarrer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut", is("EN_COURS")));

        // Statistiques
        mockMvc.perform(get("/api/stages/statistiques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total", is(1)))
                .andExpect(jsonPath("$.parStatut.EN_COURS", is(1)))
                .andExpect(jsonPath("$.sansEncadrant", is(0)));

        // Filtre par encadrant
        mockMvc.perform(get("/api/stages").param("encadrantId", enseignant.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void suiviCompletEncadrantEtEtudiant() throws Exception {
        stageService.affecterEncadrant(stage.getId(), enseignant.getId());
        stageService.demarrer(stage.getId());

        // Ajouter une étape puis la valider
        MvcResult etapeRes = mockMvc.perform(post("/api/stages/" + stage.getId() + "/etapes")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "enseignantId", enseignant.getId(),
                                "titre", "Développement API REST",
                                "ordre", 1,
                                "dateLimite", LocalDate.now().plusWeeks(2).toString()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut", is("A_FAIRE")))
                .andReturn();
        long etapeId = objectMapper.readTree(etapeRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/stages/" + stage.getId() + "/etapes/" + etapeId + "/valider")
                        .param("enseignantId", enseignant.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut", is("VALIDEE")));

        // Planifier, modifier et supprimer une réunion
        MvcResult reunionRes = mockMvc.perform(post("/api/stages/" + stage.getId() + "/reunions")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "enseignantId", enseignant.getId(),
                                "dateHeure", LocalDateTime.now().plusDays(2).withNano(0).toString(),
                                "lieu", "Salle A1",
                                "ordreDuJour", "Revue API"))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode reunionNode = objectMapper.readTree(reunionRes.getResponse().getContentAsString());
        long reunionId = reunionNode.get("id").asLong();

        mockMvc.perform(put("/api/stages/" + stage.getId() + "/reunions/" + reunionId)
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "enseignantId", enseignant.getId(),
                                "dateHeure", LocalDateTime.now().plusDays(3).withNano(0).toString(),
                                "lieu", "Salle B2",
                                "ordreDuJour", "Revue API v2",
                                "compteRendu", "Validation OK"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lieu", is("Salle B2")));

        mockMvc.perform(delete("/api/stages/" + stage.getId() + "/reunions/" + reunionId)
                        .param("enseignantId", enseignant.getId().toString()))
                .andExpect(status().isNoContent());

        // Observation encadrant
        mockMvc.perform(post("/api/stages/" + stage.getId() + "/observations")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "enseignantId", enseignant.getId(),
                                "type", "RECOMMANDATION",
                                "contenu", "Documenter les endpoints REST"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type", is("RECOMMANDATION")));

        // Avancement & livrable étudiant
        mockMvc.perform(post("/api/stages/" + stage.getId() + "/avancements")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "etudiantId", etudiant.getId(),
                                "pourcentage", 65,
                                "description", "API REST et client CSR opérationnels"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pourcentage", is(65)));

        mockMvc.perform(post("/api/stages/" + stage.getId() + "/livrables")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "etudiantId", etudiant.getId(),
                                "titre", "Collection REST",
                                "lien", "https://example.com/api-collection.json",
                                "description", "Spécification des routes"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titre", is("Collection REST")));

        // Terminer le stage (toutes les étapes sont validées)
        mockMvc.perform(post("/api/stages/" + stage.getId() + "/terminer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut", is("TERMINE")));
    }

    @Test
    void routeCsrEstAccessible() throws Exception {
        mockMvc.perform(get("/csr"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/csr/index.html"));

        mockMvc.perform(get("/csr/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gestion des stages")));
    }

    @Test
    void typeObservationInconnuRenvoie400SansDetailInterne() throws Exception {
        stageService.affecterEncadrant(stage.getId(), enseignant.getId());

        mockMvc.perform(post("/api/stages/" + stage.getId() + "/observations")
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "enseignantId", enseignant.getId(),
                                "type", "ALERTE",
                                "contenu", "Type absent de l'énumération"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", not(containsString("tn.iit"))));
    }

    @Test
    void reunionDUnAutreStageRenvoie404() throws Exception {
        Stage autreStage = demarrerUnAutreStage("API-02");
        Reunion reunion = suiviEncadrantService.planifierReunion(autreStage.getId(), enseignant.getId(),
                new Reunion(LocalDateTime.now().plusDays(1), "Salle A1", "Point d'avancement"));
        stageService.affecterEncadrant(stage.getId(), enseignant.getId());

        mockMvc.perform(delete("/api/stages/" + stage.getId() + "/reunions/" + reunion.getId())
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
