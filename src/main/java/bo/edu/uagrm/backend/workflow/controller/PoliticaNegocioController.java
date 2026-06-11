package bo.edu.uagrm.backend.workflow.controller;

import bo.edu.uagrm.backend.workflow.dto.*;
import bo.edu.uagrm.backend.workflow.service.PoliticaNegocioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/**
 * API REST del administrador sobre políticas de negocio y su workflow (nodos/conexiones).
 * <ul>
 *   <li><b>CU6</b> — CRUD de política y datos generales.</li>
 *   <li><b>CU10</b> — {@code GET /{id}/validacion-workflow} resultado de reglas del workflow.</li>
 *   <li><b>CU11</b> — {@code PATCH /{id}/estado} cambio de estado con transiciones válidas y auditoría.</li>
 *   <li><b>CU7</b> — Endpoints bajo {@code /{politicaId}/nodos} (nodos del workflow).</li>
 *   <li><b>CU8</b> — {@code POST}/{@code GET}/{@code DELETE} {@code /{politicaId}/conexiones} (conexiones entre nodos).</li>
 *   <li><b>CU9</b> — {@code PATCH .../nodos/{nodoId}/responsable} y responsable vía actualización de nodo.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/admin/politicas")
public class PoliticaNegocioController {

    private final PoliticaNegocioService politicaService;

    public PoliticaNegocioController(PoliticaNegocioService politicaService) {
        this.politicaService = politicaService;
    }

    @PostMapping
    public ResponseEntity<PoliticaResponse> crear(@Valid @RequestBody PoliticaCreateRequest request) {
        PoliticaResponse creado = politicaService.crear(request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @GetMapping
    public List<PoliticaResponse> listar() {
        return politicaService.listar();
    }

    @GetMapping("/{id}")
    public PoliticaResponse obtener(@PathVariable String id) {
        return politicaService.obtenerPorId(id);
    }

    @GetMapping("/{id}/colaboradores")
    public List<ColaboradorPoliticaResponse> listarColaboradores(@PathVariable String id) {
        return politicaService.listarColaboradores(id);
    }

    @PostMapping("/{id}/colaboradores/{adminId}")
    public ColaboradorPoliticaResponse agregarColaborador(
            @PathVariable String id,
            @PathVariable String adminId,
            @RequestParam String asignadoPorId
    ) {
        return politicaService.agregarColaborador(id, adminId, asignadoPorId);
    }

    @DeleteMapping("/{id}/colaboradores/{adminId}")
    public ResponseEntity<Void> eliminarColaborador(
            @PathVariable String id,
            @PathVariable String adminId,
            @RequestParam String removidoPorId
    ) {
        politicaService.eliminarColaborador(id, adminId, removidoPorId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/puede-editar")
    public PuedeEditarPoliticaResponse puedeEditar(
            @PathVariable String id,
            @RequestParam String usuarioId
    ) {
        return politicaService.puedeEditarPolitica(id, usuarioId);
    }

    @PutMapping("/{id}")
    public PoliticaResponse actualizar(@PathVariable String id, @Valid @RequestBody PoliticaUpdateRequest request) {
        return politicaService.actualizar(id, request);
    }

    /** CU11 — Cambia estado (transiciones permitidas; hacia GUARDADO exige validación CU10). */
    @PatchMapping("/{id}/estado")
    public PoliticaResponse cambiarEstado(@PathVariable String id, @Valid @RequestBody CambiarEstadoPoliticaRequest request) {
        return politicaService.cambiarEstado(id, request);
    }

    /** CU10 — Validar workflow (consulta; no modifica datos). Ver {@link bo.edu.uagrm.backend.workflow.service.PoliticaNegocioService#validarWorkflow}. */
    @GetMapping("/{id}/validacion-workflow")
    public WorkflowValidacionResult validarWorkflow(@PathVariable String id) {
        return politicaService.validarWorkflow(id);
    }

    @PostMapping("/{id}/workflow/guardar")
    public PoliticaResponse guardarWorkflow(
            @PathVariable String id,
            @Valid @RequestBody bo.edu.uagrm.backend.workflow.collab.WorkflowGuardarRequest request
    ) {
        return politicaService.guardarWorkflow(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        politicaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{politicaId}/nodos")
    public ResponseEntity<NodoResponse> agregarNodo(@PathVariable String politicaId, @Valid @RequestBody NodoCreateRequest request) {
        NodoResponse creado = politicaService.agregarNodo(politicaId, request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @GetMapping("/{politicaId}/nodos")
    public List<NodoResponse> listarNodos(@PathVariable String politicaId) {
        return politicaService.listarNodos(politicaId);
    }

    /** CU9 — Asignar responsable (funcionario activo) a un nodo de tipo ACTIVIDAD. */
    @PatchMapping("/{politicaId}/nodos/{nodoId}/responsable")
    public NodoResponse asignarResponsable(
            @PathVariable String politicaId,
            @PathVariable String nodoId,
            @Valid @RequestBody AsignarResponsableNodoRequest request
    ) {
        return politicaService.asignarResponsable(politicaId, nodoId, request.responsableUsuarioId());
    }

    @PatchMapping("/{politicaId}/nodos/{nodoId}")
    public NodoResponse actualizarNodo(
            @PathVariable String politicaId,
            @PathVariable String nodoId,
            @RequestBody NodoUpdateRequest request
    ) {
        return politicaService.actualizarNodo(politicaId, nodoId, request);
    }

    @DeleteMapping("/{politicaId}/nodos/{nodoId}")
    public ResponseEntity<Void> eliminarNodo(@PathVariable String politicaId, @PathVariable String nodoId) {
        politicaService.eliminarNodo(politicaId, nodoId);
        return ResponseEntity.noContent().build();
    }

    /** CU8 — Alta de conexión origen→destino; validaciones en {@link PoliticaNegocioService#agregarConexion}. */
    @PostMapping("/{politicaId}/conexiones")
    public ResponseEntity<ConexionResponse> agregarConexion(@PathVariable String politicaId, @Valid @RequestBody ConexionCreateRequest request) {
        ConexionResponse creado = politicaService.agregarConexion(politicaId, request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @GetMapping("/{politicaId}/conexiones")
    public List<ConexionResponse> listarConexiones(@PathVariable String politicaId) {
        return politicaService.listarConexiones(politicaId);
    }

    @DeleteMapping("/{politicaId}/conexiones/{conexionId}")
    public ResponseEntity<Void> eliminarConexion(@PathVariable String politicaId, @PathVariable String conexionId) {
        politicaService.eliminarConexion(politicaId, conexionId);
        return ResponseEntity.noContent().build();
    }
}

