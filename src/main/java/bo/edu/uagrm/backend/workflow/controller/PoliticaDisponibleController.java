package bo.edu.uagrm.backend.workflow.controller;

import bo.edu.uagrm.backend.workflow.dto.PoliticaResponse;
import bo.edu.uagrm.backend.workflow.service.PoliticaNegocioService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PoliticaDisponibleController {

    private final PoliticaNegocioService politicaService;

    public PoliticaDisponibleController(PoliticaNegocioService politicaService) {
        this.politicaService = politicaService;
    }

    @GetMapping("/api/politicas/disponibles")
    public List<PoliticaResponse> listarDisponibles() {
        return politicaService.listarDisponibles();
    }
}
