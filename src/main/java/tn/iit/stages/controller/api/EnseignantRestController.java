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
import tn.iit.stages.dto.EnseignantDto;
import tn.iit.stages.dto.EnseignantRequest;
import tn.iit.stages.service.EnseignantService;

/** API REST pour la gestion des enseignants encadrants. */
@RestController
@RequestMapping("/api/enseignants")
public class EnseignantRestController {

    private final EnseignantService enseignantService;

    public EnseignantRestController(EnseignantService enseignantService) {
        this.enseignantService = enseignantService;
    }

    @GetMapping
    public List<EnseignantDto> lister() {
        return enseignantService.lister().stream().map(EnseignantDto::depuis).toList();
    }

    @GetMapping("/{id}")
    public EnseignantDto trouver(@PathVariable Long id) {
        return EnseignantDto.depuis(enseignantService.trouver(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnseignantDto creer(@Valid @RequestBody EnseignantRequest request) {
        return EnseignantDto.depuis(enseignantService.creer(request.versEntite()));
    }

    @PutMapping("/{id}")
    public EnseignantDto modifier(@PathVariable Long id, @Valid @RequestBody EnseignantRequest request) {
        return EnseignantDto.depuis(enseignantService.modifier(id, request.versEntite()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        enseignantService.supprimer(id);
    }
}
