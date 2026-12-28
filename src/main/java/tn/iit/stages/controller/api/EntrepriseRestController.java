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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.EntrepriseDto;
import tn.iit.stages.dto.EntrepriseRequest;
import tn.iit.stages.service.EntrepriseService;

/** API REST pour la gestion des entreprises d'accueil. */
@RestController
@RequestMapping("/api/entreprises")
public class EntrepriseRestController {

    private final EntrepriseService entrepriseService;

    public EntrepriseRestController(EntrepriseService entrepriseService) {
        this.entrepriseService = entrepriseService;
    }

    @GetMapping
    public List<EntrepriseDto> lister() {
        return entrepriseService.lister().stream().map(EntrepriseDto::depuis).toList();
    }

    @GetMapping("/{id}")
    public EntrepriseDto trouver(@PathVariable Long id) {
        return EntrepriseDto.depuis(entrepriseService.trouver(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EntrepriseDto creer(@Valid @RequestBody EntrepriseRequest request) {
        return EntrepriseDto.depuis(entrepriseService.creer(request.versEntite()));
    }

    @PutMapping("/{id}")
    public EntrepriseDto modifier(@PathVariable Long id, @Valid @RequestBody EntrepriseRequest request) {
        return EntrepriseDto.depuis(entrepriseService.modifier(id, request.versEntite()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        entrepriseService.supprimer(id);
    }
}
