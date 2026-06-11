package bo.edu.uagrm.backend.workflow.task.controller;

import bo.edu.uagrm.backend.workflow.task.dto.TareaCompletarRequest;
import bo.edu.uagrm.backend.workflow.task.dto.TareaGuardarFormularioRequest;
import bo.edu.uagrm.backend.workflow.task.dto.TareaCreateRequest;
import bo.edu.uagrm.backend.workflow.task.dto.TareaResponse;
import bo.edu.uagrm.backend.workflow.task.model.EstadoTarea;
import bo.edu.uagrm.backend.workflow.task.service.TareaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
public class TareaController {

    private final TareaService tareaService;

    public TareaController(TareaService tareaService) {
        this.tareaService = tareaService;
    }

    @PostMapping("/api/admin/politicas/{politicaId}/tareas")
    public ResponseEntity<TareaResponse> crear(@PathVariable String politicaId, @Valid @RequestBody TareaCreateRequest request) {
        TareaResponse creado = tareaService.crear(politicaId, request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @GetMapping("/api/admin/politicas/{politicaId}/tareas")
    public List<TareaResponse> listarPorPolitica(@PathVariable String politicaId) {
        return tareaService.listarPorPolitica(politicaId);
    }

    @GetMapping("/api/funcionario/tareas")
    public List<TareaResponse> listarPorAsignado(
            @RequestParam String asignadoUsuarioId,
            @RequestParam(required = false) EstadoTarea estado
    ) {
        return tareaService.listarPorAsignado(asignadoUsuarioId, estado);
    }

    @PostMapping("/api/funcionario/tareas/{tareaId}/completar")
    public TareaResponse completar(
            @PathVariable String tareaId,
            @RequestParam(required = false) String asignadoUsuarioId,
            @Valid @RequestBody TareaCompletarRequest request
    ) {
        return tareaService.completar(tareaId, asignadoUsuarioId, request);
    }

    /**
     * CU14: Guardar formulario (respuestas + registro) sin completar la tarea.
     * El usuario puede seguir editando y completar más adelante (CU13).
     */
    @PatchMapping("/api/funcionario/tareas/{tareaId}/formulario")
    public TareaResponse guardarFormulario(
            @PathVariable String tareaId,
            @RequestParam(required = false) String asignadoUsuarioId,
            @RequestBody TareaGuardarFormularioRequest request
    ) {
        return tareaService.guardarFormulario(tareaId, asignadoUsuarioId, request);
    }
}

