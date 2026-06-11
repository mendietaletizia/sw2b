package bo.edu.uagrm.backend.ia.controller;

import bo.edu.uagrm.backend.ia.dto.*;
import bo.edu.uagrm.backend.ia.service.IaService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ia")
public class IaController {

    private final IaService iaService;

    public IaController(IaService iaService) {
        this.iaService = iaService;
    }

    @PostMapping("/sugerir-politica")
    public SugerirPoliticaIaResponse sugerirPolitica(@RequestBody SugerirPoliticaIaRequest request) {
        return iaService.sugerirPolitica(request);
    }

    @PostMapping("/extraer-datos")
    public ExtraerDatosIaResponse extraerDatos(@RequestBody ExtraerDatosIaRequest request) {
        return iaService.extraerDatos(request);
    }

    @PostMapping("/sugerir-formulario")
    public SugerirFormularioIaResponse sugerirFormulario(@RequestBody SugerirFormularioIaRequest request) {
        return iaService.sugerirFormulario(request);
    }

    @PostMapping("/analizar-documento")
    public AnalizarDocumentoIaResponse analizarDocumento(@RequestBody AnalizarDocumentoIaRequest request) {
        return iaService.analizarDocumento(request);
    }

    @PostMapping("/generar-diagrama-actividades")
    public GenerarDiagramaActividadesIaResponse generarDiagramaActividades(@RequestBody GenerarDiagramaActividadesIaRequest request) {
        return iaService.generarDiagramaActividades(request);
    }
}
