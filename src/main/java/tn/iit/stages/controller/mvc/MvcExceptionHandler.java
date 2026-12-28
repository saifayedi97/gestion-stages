package tn.iit.stages.controller.mvc;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import tn.iit.stages.exception.RegleMetierException;
import tn.iit.stages.exception.RessourceIntrouvableException;

/** Traduit les exceptions métier en pages d'erreur dédiées pour l'interface SSR. */
@ControllerAdvice(basePackages = "tn.iit.stages.controller.mvc")
public class MvcExceptionHandler {

    @ExceptionHandler(RessourceIntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String gererIntrouvable(RessourceIntrouvableException ex, Model model) {
        model.addAttribute("message", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler(RegleMetierException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String gererRegleMetier(RegleMetierException ex, Model model) {
        model.addAttribute("titre", "Opération refusée");
        model.addAttribute("code", 409);
        model.addAttribute("message", ex.getMessage());
        return "error/erreur";
    }
}
