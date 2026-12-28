package tn.iit.stages.controller.api;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Point d'entrée de l'interface web CSR (Single-Page Application statique). */
@Controller
public class CsrRouteController {

    @GetMapping({"/csr", "/csr/"})
    public String index() {
        return "forward:/csr/index.html";
    }
}
