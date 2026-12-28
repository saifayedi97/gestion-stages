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
import tn.iit.stages.dto.EtudiantDto;
import tn.iit.stages.dto.EtudiantRequest;
import tn.iit.stages.service.EtudiantService;

/** API REST pour la gestion des étudiants. */
@RestController
@RequestMapping("/api/etudiants")
public class EtudiantRestController {

    private final EtudiantService etudiantService;

    public EtudiantRestController(EtudiantService etudiantService) {
        this.etudiantService = etudiantService;
    }

    @GetMapping
    public List<EtudiantDto> lister() {
        return etudiantService.lister().stream().map(EtudiantDto::depuis).toList();
    }

    @GetMapping("/{id}")
    public EtudiantDto trouver(@PathVariable Long id) {
        return EtudiantDto.depuis(etudiantService.trouver(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EtudiantDto creer(@Valid @RequestBody EtudiantRequest request) {
        return EtudiantDto.depuis(etudiantService.creer(request.versEntite()));
    }

    @PutMapping("/{id}")
    public EtudiantDto modifier(@PathVariable Long id, @Valid @RequestBody EtudiantRequest request) {
        return EtudiantDto.depuis(etudiantService.modifier(id, request.versEntite()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        etudiantService.supprimer(id);
    }
}
