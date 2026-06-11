package bo.edu.uagrm.backend.workflow.controller;

import bo.edu.uagrm.backend.workflow.dto.CuelloBotellaResponse;
import bo.edu.uagrm.backend.workflow.service.CuelloBotellaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/metricas/cuellos-botella")
public class CuelloBotellaController {

    private final CuelloBotellaService cuelloBotellaService;

    public CuelloBotellaController(CuelloBotellaService cuelloBotellaService) {
        this.cuelloBotellaService = cuelloBotellaService;
    }

    @GetMapping
    public CuelloBotellaResponse analizar(@RequestParam(required = false) String politicaId) {
        return cuelloBotellaService.analizar(politicaId);
    }
}
