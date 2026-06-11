package bo.edu.uagrm.backend.workflow.form.controller;

import bo.edu.uagrm.backend.workflow.form.dto.FormularioResponse;
import bo.edu.uagrm.backend.workflow.form.dto.FormularioUpsertRequest;
import bo.edu.uagrm.backend.workflow.form.service.FormularioDefService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/admin/politicas/{politicaId}/formularios")
public class FormularioDefController {

    private final FormularioDefService formularioService;

    public FormularioDefController(FormularioDefService formularioService) {
        this.formularioService = formularioService;
    }

    @PutMapping("/nodos/{nodoId}")
    public ResponseEntity<FormularioResponse> upsert(@PathVariable String politicaId, @PathVariable String nodoId, @Valid @RequestBody FormularioUpsertRequest request) {
        FormularioResponse saved = formularioService.upsert(politicaId, nodoId, request);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .replacePath("/api/admin/politicas/{politicaId}/formularios/nodos/{nodoId}")
                .buildAndExpand(politicaId, nodoId)
                .toUri();
        return ResponseEntity.ok().location(location).body(saved);
    }

    @GetMapping("/nodos/{nodoId}")
    public FormularioResponse obtenerPorNodo(@PathVariable String politicaId, @PathVariable String nodoId) {
        return formularioService.obtenerPorNodo(politicaId, nodoId);
    }

    @GetMapping
    public List<FormularioResponse> listar(@PathVariable String politicaId) {
        return formularioService.listarPorPolitica(politicaId);
    }
}

