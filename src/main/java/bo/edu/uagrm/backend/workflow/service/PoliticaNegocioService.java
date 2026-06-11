package bo.edu.uagrm.backend.workflow.service;

import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.administracion.repository.AreaRepository;
import bo.edu.uagrm.backend.administracion.repository.RolRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.model.Rol;
import bo.edu.uagrm.backend.model.Usuario;
import bo.edu.uagrm.backend.workflow.form.repository.FormularioDefRepository;
import bo.edu.uagrm.backend.workflow.dto.*;
import bo.edu.uagrm.backend.workflow.model.*;
import bo.edu.uagrm.backend.workflow.repository.ConexionFlujoRepository;
import bo.edu.uagrm.backend.workflow.repository.HistorialEdicionWorkflowRepository;
import bo.edu.uagrm.backend.workflow.repository.NodoFlujoRepository;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import bo.edu.uagrm.backend.workflow.task.repository.TareaRepository;
import bo.edu.uagrm.backend.workflow.collab.PoliticaCollabHub;
import bo.edu.uagrm.backend.workflow.collab.WorkflowCollaborationSocketService;
import bo.edu.uagrm.backend.workflow.collab.WorkflowGuardarRequest;
import bo.edu.uagrm.backend.tramite.repository.TramiteRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.Comparator;
import java.util.stream.Collectors;

/**
 * LÃ³gica de negocio del workflow y de las polÃ­ticas.
 * <ul>
 *   <li><b>CU6 â€” Gestionar polÃ­tica de negocio:</b> alta/listado/consulta/actualizaciÃ³n de datos generales.</li>
 *   <li><b>CU10 â€” Validar workflow:</b> inicio/fin Ãºnicos y alcanzables, conexiones coherentes, decisiones con
 *   al menos dos salidas, actividades con responsable vÃ¡lido ({@link #validarWorkflow(String)}).</li>
 *   <li><b>CU11 â€” Cambiar estado de polÃ­tica:</b> transiciones permitidas, validaciÃ³n CU10 al pasar a
 *   {@link EstadoPoliticaNegocio#GUARDADO}, auditorÃ­a de fecha y usuario ({@link #cambiarEstado(String, CambiarEstadoPoliticaRequest)}).</li>
 *   <li><b>CU7 â€” Configurar nodos del workflow:</b> crear/actualizar nodos, posiciÃ³n, responsable en actividades;
 *   reglas de un solo INICIO y flujo solo en {@code EDITAR}.</li>
 *   <li><b>CU8 â€” Crear conexiones entre nodos:</b> validaciÃ³n de origen/destino, tipo, condiciÃ³n si aplica,
 *   duplicados y precondiciÃ³n de al menos dos nodos (mÃ©todo {@link #agregarConexion(String, ConexionCreateRequest)}).</li>
 *   <li><b>CU9 â€” Asignar responsable a actividad:</b> solo nodos {@link TipoNodoFlujo#ACTIVIDAD}; el usuario debe
 *   existir, estar activo y tener rol FUNCIONARIO ({@link #asignarResponsable(String, String, String)},
 *   {@link #actualizarNodo(String, String, NodoUpdateRequest)}, {@link #agregarNodo(String, NodoCreateRequest)}).</li>
 * </ul>
 * API REST expuesta en {@link bo.edu.uagrm.backend.workflow.controller.PoliticaNegocioController}.
 */
@Service
public class PoliticaNegocioService {

    private final PoliticaNegocioRepository politicaRepository;
    private final NodoFlujoRepository nodoRepository;
    private final ConexionFlujoRepository conexionRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final AreaRepository areaRepository;
    private final FormularioDefRepository formularioRepository;
    private final TareaRepository tareaRepository;
    private final HistorialEdicionWorkflowRepository historialEdicionRepository;
    private final PoliticaCollabHub collabHub;
    private final WorkflowCollaborationSocketService collabSocketService;
    private final TramiteRepository tramiteRepository;

    public PoliticaNegocioService(
            PoliticaNegocioRepository politicaRepository,
            NodoFlujoRepository nodoRepository,
            ConexionFlujoRepository conexionRepository,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            AreaRepository areaRepository,
            FormularioDefRepository formularioRepository,
            TareaRepository tareaRepository,
            HistorialEdicionWorkflowRepository historialEdicionRepository,
            PoliticaCollabHub collabHub,
            WorkflowCollaborationSocketService collabSocketService,
            TramiteRepository tramiteRepository
    ) {
        this.politicaRepository = politicaRepository;
        this.nodoRepository = nodoRepository;
        this.conexionRepository = conexionRepository;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.areaRepository = areaRepository;
        this.formularioRepository = formularioRepository;
        this.tareaRepository = tareaRepository;
        this.historialEdicionRepository = historialEdicionRepository;
        this.collabHub = collabHub;
        this.collabSocketService = collabSocketService;
        this.tramiteRepository = tramiteRepository;
    }

    /** CU6 â€” Alta: nombre Ãºnico, descripciÃ³n, creador vÃ¡lido; estado inicial {@link EstadoPoliticaNegocio#EDITAR}. */
    public PoliticaResponse crear(PoliticaCreateRequest request) {
        if (!usuarioRepository.existsById(request.creadorUsuarioId())) {
            throw new BadRequestException("El creadorUsuarioId no existe");
        }
        String nombre = request.nombre().trim();
        if (nombre.isEmpty()) {
            throw new BadRequestException("El nombre es obligatorio.");
        }
        if (politicaRepository.findByNombreIgnoreCase(nombre).isPresent()) {
            throw new BadRequestException("Ya existe una polÃ­tica de negocio con ese nombre.");
        }
        String descripcion = normalizarDescripcion(request.descripcion());
        PoliticaNegocio politica = new PoliticaNegocio(nombre, descripcion, request.creadorUsuarioId());
        politica.setColaboradoresUsuarioIds(List.of());
        politica.setSwimlanes(new ArrayList<>(defaultSwimlanesDef()));
        politica.setEstadoCambiadoEn(politica.getCreatedAt());
        politica.setEstadoCambiadoPorUsuarioId(request.creadorUsuarioId());
        return toResponse(politicaRepository.save(politica));
    }

    public List<PoliticaResponse> listar() {
        return politicaRepository.findAll().stream().map(this::toResponse).toList();
    }

    public List<PoliticaResponse> listarDisponibles() {
        return politicaRepository.findAll().stream()
                .filter(p -> p.getEstado() == EstadoPoliticaNegocio.GUARDADO)
                .map(this::toResponse)
                .toList();
    }

    public PoliticaResponse obtenerPorId(String id) {
        return toResponse(obtenerEntidad(id));
    }

    public PoliticaResponse guardarWorkflow(String politicaId, WorkflowGuardarRequest request) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException("Solo se puede guardar el flujo cuando la política está en estado EDICION");
        }
        String usuarioId = normalizarIdOpcional(request.usuarioId());
        if (usuarioId == null) {
            throw new BadRequestException("El usuarioId es obligatorio.");
        }
        PuedeEditarPoliticaResponse permiso = puedeEditarPolitica(politicaId, usuarioId);
        if (!permiso.puedeEditar()) {
            throw new BadRequestException("Sin permiso para guardar esta política.");
        }
        long versionActual = politica.getVersionWorkflow() == null ? 1L : politica.getVersionWorkflow();
        Long versionSolicitada = request.versionWorkflow();
        if (versionSolicitada != null && !Objects.equals(versionSolicitada, versionActual)) {
            throw new BadRequestException("El flujo fue modificado por otro colaborador. Recargue antes de guardar.");
        }
        politica.setVersionWorkflow(versionActual + 1);
        politica.touch();
        PoliticaNegocio saved = politicaRepository.save(politica);
        registrarCambioWorkflow(politicaId, usuarioId, "WORKFLOW_GUARDADO", "Se confirmó el guardado del workflow.");
        collabHub.publishGraphChanged(politicaId, "WORKFLOW_GUARDADO");
        collabSocketService.broadcastSystemEvent(
                politicaId,
                "WORKFLOW_GUARDADO",
                "Otro colaborador guardó cambios. Recargue el flujo.",
                Map.of("versionWorkflow", saved.getVersionWorkflow())
        );
        return toResponse(saved);
    }

    public List<ColaboradorPoliticaResponse> listarColaboradores(String politicaId) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        return politica.getColaboradoresUsuarioIds().stream()
                .map(usuarioRepository::findById)
                .flatMap(Optional::stream)
                .map(u -> new ColaboradorPoliticaResponse(u.getId(), u.getNombre(), u.getCorreo()))
                .toList();
    }

    public ColaboradorPoliticaResponse agregarColaborador(String politicaId, String adminId, String asignadoPorId) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        validarPropietario(politica, asignadoPorId);
        Usuario admin = validarAdministradorActivo(adminId);
        if (adminId.equals(politica.getCreadorUsuarioId())) {
            throw new BadRequestException("El propietario ya tiene acceso de ediciÃ³n.");
        }
        List<String> colaboradores = new ArrayList<>(politica.getColaboradoresUsuarioIds());
        if (colaboradores.contains(adminId)) {
            throw new BadRequestException("Ese administrador ya es colaborador.");
        }
        colaboradores.add(adminId);
        politica.setColaboradoresUsuarioIds(colaboradores);
        politica.touch();
        politicaRepository.save(politica);
        registrarCambioWorkflow(politicaId, asignadoPorId, "COLABORADOR_AGREGADO", "Se agregÃ³ colaborador: " + admin.getNombre());
        return new ColaboradorPoliticaResponse(admin.getId(), admin.getNombre(), admin.getCorreo());
    }

    public void eliminarColaborador(String politicaId, String adminId, String removidoPorId) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        validarPropietario(politica, removidoPorId);
        List<String> colaboradores = new ArrayList<>(politica.getColaboradoresUsuarioIds());
        if (!colaboradores.remove(adminId)) {
            return;
        }
        politica.setColaboradoresUsuarioIds(colaboradores);
        politica.touch();
        politicaRepository.save(politica);
        registrarCambioWorkflow(politicaId, removidoPorId, "COLABORADOR_ELIMINADO", "Se eliminÃ³ colaborador: " + adminId);
    }

    public PuedeEditarPoliticaResponse puedeEditarPolitica(String politicaId, String usuarioId) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        if (usuarioId == null || usuarioId.isBlank()) {
            return new PuedeEditarPoliticaResponse(false, false, false, "Usuario no indicado.");
        }
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado"));
        Rol rol = rolRepository.findById(usuario.getRolId())
                .orElseThrow(() -> new BadRequestException("Rol no encontrado"));
        if (!esAdministrador(rol)) {
            return new PuedeEditarPoliticaResponse(false, false, false, "Solo un administrador puede editar políticas.");
        }
        boolean propietario = usuarioId.equals(politica.getCreadorUsuarioId());
        boolean colaborador = politica.getColaboradoresUsuarioIds() != null
                && politica.getColaboradoresUsuarioIds().contains(usuarioId);
        boolean puedeEditar = propietario || colaborador;
        String mensaje = puedeEditar
                ? "Puede editar la política."
                : "No tienes permiso de edición sobre esta política.";
        return new PuedeEditarPoliticaResponse(puedeEditar, propietario, colaborador, mensaje);
    }

    /** CU6 â€” Datos generales solo en {@link EstadoPoliticaNegocio#EDITAR}; nombre Ãºnico; colaboradores existentes. */
    public PoliticaResponse actualizar(String id, PoliticaUpdateRequest request) {
        PoliticaNegocio politica = obtenerEntidad(id);
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException(
                    "Solo se pueden modificar los datos generales de la polÃ­tica en estado EDICION."
            );
        }
        String nombre = request.nombre().trim();
        if (nombre.isEmpty()) {
            throw new BadRequestException("El nombre es obligatorio.");
        }
        politicaRepository.findByNombreIgnoreCase(nombre).ifPresent(otra -> {
            if (!otra.getId().equals(id)) {
                throw new BadRequestException("Ya existe una polÃ­tica de negocio con ese nombre.");
            }
        });
        politica.setNombre(nombre);
        politica.setDescripcion(normalizarDescripcion(request.descripcion()));
        List<String> colaboradores = request.colaboradoresUsuarioIds() == null
                ? List.of()
                : request.colaboradoresUsuarioIds().stream()
                        .filter(Objects::nonNull)
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList();
        for (String uid : colaboradores) {
            validarAdministradorActivo(uid);
        }
        politica.setColaboradoresUsuarioIds(colaboradores);
        if (request.swimlanes() != null) {
            politica.setSwimlanes(validarYConvertirSwimlanes(request.swimlanes()));
        }
        politica.touch();
        PoliticaNegocio saved = politicaRepository.save(politica);
        registrarCambioWorkflow(id, politica.getCreadorUsuarioId(), "POLITICA_ACTUALIZADA", "Se actualizaron los datos generales de la polÃ­tica.");
        collabHub.publishGraphChanged(id, "POLITICA_UPDATED");
        return toResponse(saved);
    }

    /**
     * CU11 â€” Cambia el estado respetando transiciones, valida el workflow (CU10) al pasar a {@link EstadoPoliticaNegocio#GUARDADO}
     * y registra fecha y usuario del cambio. Si el estado solicitado coincide con el actual, no modifica ni re-audita.
     */
    public PoliticaResponse cambiarEstado(String id, CambiarEstadoPoliticaRequest request) {
        PoliticaNegocio politica = obtenerEntidad(id);
        EstadoPoliticaNegocio actual = politica.getEstado();
        EstadoPoliticaNegocio siguiente = request.estado();
        if (actual == siguiente) {
            return toResponse(politica);
        }
        validarTransicionEstadoPermitida(actual, siguiente);

        if (siguiente == EstadoPoliticaNegocio.GUARDADO) {
            WorkflowValidacionResult r = validarWorkflow(id);
            if (!r.valido()) {
                throw new BadRequestException("No se puede pasar a GUARDADO: " + String.join(" | ", r.errores()));
            }
        }

        String uid = normalizarIdOpcional(request.usuarioCambioEstadoId());
        if (uid == null) {
            throw new BadRequestException("El usuario que realiza el cambio de estado es obligatorio.");
        }
        if (!usuarioRepository.existsById(uid)) {
            throw new BadRequestException("El usuario indicado para el cambio de estado no existe.");
        }

        politica.setEstado(siguiente);
        politica.setEstadoCambiadoEn(Instant.now());
        politica.setEstadoCambiadoPorUsuarioId(uid);
        politica.touch();
        PoliticaNegocio saved = politicaRepository.save(politica);
        registrarCambioWorkflow(id, uid, "ESTADO_ACTUALIZADO", "La polÃ­tica cambiÃ³ a estado " + siguiente + ".");
        collabHub.publishGraphChanged(id, "POLITICA_STATE_CHANGED");
        return toResponse(saved);
    }

    /**
     * CU11 â€” Matriz de transiciones: {@code EDITAR}â†”{@code PENDIENTE_REVISION}, ambos hacia {@code GUARDADO} (con CU10),
     * y desde {@code GUARDADO} solo vuelta a {@code EDITAR}.
     */
    private static void validarTransicionEstadoPermitida(EstadoPoliticaNegocio desde, EstadoPoliticaNegocio hasta) {
        boolean ok = switch (desde) {
            case EDICION -> hasta == EstadoPoliticaNegocio.PENDIENTE_REVISION || hasta == EstadoPoliticaNegocio.GUARDADO;
            case PENDIENTE_REVISION -> hasta == EstadoPoliticaNegocio.GUARDADO || hasta == EstadoPoliticaNegocio.EDICION;
            case GUARDADO -> hasta == EstadoPoliticaNegocio.EDICION;
        };
        if (!ok) {
            throw new BadRequestException("TransiciÃ³n de estado no permitida: " + desde + " â†’ " + hasta);
        }
    }

    /**
     * CU10 â€” Comprueba reglas mÃ­nimas del workflow para ejecuciÃ³n de trÃ¡mites: un solo INICIO, al menos un FIN,
     * conexiones coherentes, todos los nodos alcanzables desde INICIO (sin â€œsueltosâ€), decisiones con al menos
     * dos salidas, actividades con responsable activo rol FUNCIONARIO. No persiste cambios.
     */
    public WorkflowValidacionResult validarWorkflow(String politicaId) {
        validarExistePolitica(politicaId);

        List<String> errores = new ArrayList<>();
        List<String> advertencias = new ArrayList<>();

        PoliticaNegocio politicaEnt = obtenerEntidad(politicaId);
        List<NodoFlujo> nodos = nodoRepository.findByPoliticaId(politicaId);
        List<ConexionFlujo> conexiones = conexionRepository.findByPoliticaId(politicaId);

        Map<String, NodoFlujo> nodosPorId = nodos.stream().collect(Collectors.toMap(NodoFlujo::getId, n -> n));

        List<SwimlaneDef> carriles = politicaEnt.getSwimlanes() == null || politicaEnt.getSwimlanes().isEmpty()
                ? defaultSwimlanesDef()
                : politicaEnt.getSwimlanes();

        if (nodos.isEmpty()) {
            errores.add("El workflow no tiene nodos");
        } else if (conexiones.isEmpty()) {
            errores.add("El workflow debe tener al menos una conexiÃ³n entre nodos.");
        }

        for (ConexionFlujo c : conexiones) {
            if (!politicaId.equals(c.getPoliticaId())) {
                errores.add("Hay una conexiÃ³n con politicaId inconsistente");
            }
            if (!nodosPorId.containsKey(c.getDesdeNodoId()) || !nodosPorId.containsKey(c.getHastaNodoId())) {
                errores.add("Hay conexiones que referencian nodos inexistentes");
            }
            if (c.getTipo() == TipoConexionFlujo.CONDICIONAL) {
                if (c.getCondicionEtiqueta() == null || c.getCondicionEtiqueta().isBlank()) {
                    errores.add("ConexiÃ³n CONDICIONAL sin etiqueta de condiciÃ³n");
                }
            }
        }

        long nInicio = nodos.stream().filter(n -> n.getTipo() == TipoNodoFlujo.INICIO).count();
        if (nInicio == 0) {
            errores.add("Debe existir un nodo INICIO");
        }
        if (nInicio > 1) {
            errores.add("Solo puede existir un nodo INICIO");
        }

        long nFin = nodos.stream().filter(n -> n.getTipo() == TipoNodoFlujo.FIN).count();
        if (nFin == 0) {
            errores.add("Debe existir al menos un nodo FIN");
        }

        String inicioId = null;
        if (nInicio == 1) {
            final String idInicio = nodos.stream()
                    .filter(n -> n.getTipo() == TipoNodoFlujo.INICIO)
                    .findFirst()
                    .orElseThrow()
                    .getId();
            inicioId = idInicio;
            boolean haySalida = conexiones.stream().anyMatch(c -> idInicio.equals(c.getDesdeNodoId()));
            if (!haySalida) {
                errores.add("El nodo INICIO debe tener al menos una conexiÃ³n de salida");
            }
        }

        for (NodoFlujo n : nodos) {
            String lid = normalizarIdOpcional(n.getLaneId());
            if (lid != null && !carriles.isEmpty()) {
                boolean okLane = carriles.stream().anyMatch(s -> s.getId().equals(lid));
                if (!okLane) {
                    errores.add("Nodo \"" + n.getNombre() + "\" referencia un carril inexistente: " + lid);
                }
            }
        }

        for (NodoFlujo n : nodos) {
            if (n.getTipo() == TipoNodoFlujo.ACTIVIDAD) {
                String rid = normalizarIdOpcional(n.getResponsableUsuarioId());
                if (rid == null) {
                    errores.add("Actividad sin responsable asignado: " + n.getNombre());
                } else {
                    try {
                        validarResponsableFuncionarioActivo(rid);
                    } catch (BadRequestException e) {
                        errores.add("Actividad \"" + n.getNombre() + "\": " + e.getMessage());
                    }
                }
            }
        }

        if (inicioId != null && !nodos.isEmpty()) {
            Set<String> alcanzables = alcanzablesDesde(inicioId, conexiones, nodosPorId);
            boolean finAlcanzable = nodos.stream()
                    .anyMatch(n -> n.getTipo() == TipoNodoFlujo.FIN && alcanzables.contains(n.getId()));
            if (!finAlcanzable) {
                errores.add("No existe camino desde INICIO hasta ningÃºn nodo FIN");
            }
            for (NodoFlujo n : nodos) {
                if (n.getTipo() == TipoNodoFlujo.NOTA) {
                    continue;
                }
                if (!alcanzables.contains(n.getId())) {
                    errores.add("Nodo no conectado al flujo (no alcanzable desde INICIO): " + n.getNombre()
                            + " (" + n.getTipo() + ")");
                }
            }
            for (NodoFlujo n : nodos) {
                long salidas = conexiones.stream().filter(c -> n.getId().equals(c.getDesdeNodoId())).count();
                long entradas = conexiones.stream().filter(c -> n.getId().equals(c.getHastaNodoId())).count();
                if (n.getTipo() == TipoNodoFlujo.DECISION && salidas < 2) {
                    errores.add("Nodo DECISIÃ“N con menos de 2 salidas (decisiÃ³n incompleta): " + n.getNombre());
                }
                if (n.getTipo() == TipoNodoFlujo.MERGE && entradas < 2) {
                    errores.add("Nodo MERGE con menos de 2 entradas: " + n.getNombre());
                }
                if (n.getTipo() == TipoNodoFlujo.FORK && salidas < 2) {
                    errores.add("Nodo FORK con menos de 2 salidas: " + n.getNombre());
                }
                if (n.getTipo() == TipoNodoFlujo.JOIN && entradas < 2) {
                    errores.add("Nodo JOIN con menos de 2 entradas: " + n.getNombre());
                }
            }
        }

        return new WorkflowValidacionResult(errores.isEmpty(), List.copyOf(errores), List.copyOf(advertencias));
    }

    private Set<String> alcanzablesDesde(String inicioId, List<ConexionFlujo> conexiones, Map<String, NodoFlujo> nodosPorId) {
        Map<String, List<String>> adj = new HashMap<>();
        for (ConexionFlujo c : conexiones) {
            if (!nodosPorId.containsKey(c.getDesdeNodoId()) || !nodosPorId.containsKey(c.getHastaNodoId())) {
                continue;
            }
            adj.computeIfAbsent(c.getDesdeNodoId(), k -> new ArrayList<>()).add(c.getHastaNodoId());
        }
        Set<String> visitados = new HashSet<>();
        ArrayDeque<String> cola = new ArrayDeque<>();
        cola.add(inicioId);
        visitados.add(inicioId);
        while (!cola.isEmpty()) {
            String u = cola.removeFirst();
            for (String v : adj.getOrDefault(u, List.of())) {
                if (nodosPorId.containsKey(v) && visitados.add(v)) {
                    cola.add(v);
                }
            }
        }
        return visitados;
    }

    public void eliminar(String id) {
        obtenerEntidad(id);
        if (tramiteRepository.existsByPoliticaId(id)) {
            throw new BadRequestException("No se puede eliminar la polÃ­tica porque tiene trÃ¡mites asociados.");
        }

        var tareas = tareaRepository.findByPoliticaId(id);
        if (!tareas.isEmpty()) {
            tareaRepository.deleteAll(tareas);
        }

        var formularios = formularioRepository.findByPoliticaId(id);
        if (!formularios.isEmpty()) {
            formularioRepository.deleteAll(formularios);
        }

        var conexiones = conexionRepository.findByPoliticaId(id);
        if (!conexiones.isEmpty()) {
            conexionRepository.deleteAll(conexiones);
        }

        var nodos = nodoRepository.findByPoliticaId(id);
        if (!nodos.isEmpty()) {
            nodoRepository.deleteAll(nodos);
        }

        politicaRepository.deleteById(id);
    }

    /**
     * CU7 â€” Crear nodo (inicio/actividad/decisiÃ³n/fin) en el flujo de una polÃ­tica.
     * PrecondiciÃ³n: polÃ­tica en {@link EstadoPoliticaNegocio#EDITAR}. ExcepciÃ³n CU7: solo un nodo {@link TipoNodoFlujo#INICIO}.
     */
    public NodoResponse agregarNodo(String politicaId, NodoCreateRequest request) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException("Solo se puede editar el flujo cuando la polÃ­tica estÃ¡ en estado EDICION");
        }

        if (request.tipo() == TipoNodoFlujo.INICIO) {
            long inicios = nodoRepository.findByPoliticaId(politicaId).stream()
                    .filter(n -> n.getTipo() == TipoNodoFlujo.INICIO)
                    .count();
            if (inicios >= 1) {
                throw new BadRequestException("Solo puede existir un nodo INICIO en el workflow de esta polÃ­tica.");
            }
        }

        String responsableId = normalizarIdOpcional(request.responsableUsuarioId());
        if (responsableId != null) {
            if (request.tipo() != TipoNodoFlujo.ACTIVIDAD) {
                throw new BadRequestException("Solo los nodos de tipo ACTIVIDAD pueden tener responsable asignado.");
            }
            validarResponsableFuncionarioActivo(responsableId);
        }

        NodoFlujo nodo = new NodoFlujo(
                politicaId,
                request.tipo(),
                request.nombre().trim(),
                request.descripcion(),
                responsableId
        );
        if (request.posX() != null) {
            nodo.setPosX(request.posX());
        }
        if (request.posY() != null) {
            nodo.setPosY(request.posY());
        }
        String laneId = normalizarIdOpcional(request.laneId());
        if (laneId != null) {
            validarLaneEnPolitica(politica, laneId);
            nodo.setLaneId(laneId);
        }
        String areaIdNodo = normalizarIdOpcional(request.areaId());
        if (areaIdNodo != null) {
            if (!areaRepository.existsById(areaIdNodo)) {
                throw new BadRequestException("El areaId no existe");
            }
            nodo.setAreaId(areaIdNodo);
        }
        NodoFlujo saved = nodoRepository.save(nodo);
        registrarCambioWorkflow(politicaId, politica.getCreadorUsuarioId(), "NODE_CREATED", "Se creÃ³ el nodo " + saved.getNombre() + ".");
        collabHub.publishGraphChanged(politicaId, "NODE_CREATED");
        return toResponse(saved);
    }

    public List<NodoResponse> listarNodos(String politicaId) {
        validarExistePolitica(politicaId);
        return nodoRepository.findByPoliticaId(politicaId).stream().map(this::toResponse).toList();
    }

    /**
     * CU8 â€” Registrar una conexiÃ³n origenâ†’destino dentro de la polÃ­tica (visible luego en el editor).
     * Valida: polÃ­tica en {@link EstadoPoliticaNegocio#EDITAR}, al menos dos nodos, nodos existentes en la polÃ­tica,
     * no autoconexiÃ³n, tipo {@link TipoConexionFlujo#CONDICIONAL} con etiqueta, y no duplicar el mismo tramo/tipo
     * (para condicionales, misma etiqueta ignorando mayÃºsculas).
     */
    public ConexionResponse agregarConexion(String politicaId, ConexionCreateRequest request) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException("Solo se puede editar el flujo cuando la polÃ­tica estÃ¡ en estado EDICION");
        }

        List<NodoFlujo> nodosPolitica = nodoRepository.findByPoliticaId(politicaId);
        if (nodosPolitica.size() < 2) {
            throw new BadRequestException("Se requieren al menos dos nodos en el workflow para crear una conexiÃ³n.");
        }

        String desde = request.desdeNodoId().trim();
        String hasta = request.hastaNodoId().trim();
        if (desde.equals(hasta)) {
            throw new BadRequestException("El nodo origen y el destino no pueden ser el mismo.");
        }

        validarNodoDePolitica(politicaId, desde);
        validarNodoDePolitica(politicaId, hasta);

        if (request.tipo() == TipoConexionFlujo.CONDICIONAL && (request.condicionEtiqueta() == null || request.condicionEtiqueta().isBlank())) {
            throw new BadRequestException("condicionEtiqueta es obligatoria cuando el tipo es CONDICIONAL");
        }

        validarConexionNoDuplicada(politicaId, desde, hasta, request.tipo(), request.condicionEtiqueta());

        ConexionFlujo conexion = new ConexionFlujo(
                politicaId,
                desde,
                hasta,
                request.tipo(),
                normalizarCondicionEtiqueta(request.condicionEtiqueta())
        );
        ConexionFlujo saved = conexionRepository.save(conexion);
        registrarCambioWorkflow(politicaId, politica.getCreadorUsuarioId(), "EDGE_CREATED", "Se creÃ³ una conexiÃ³n entre nodos.");
        collabHub.publishGraphChanged(politicaId, "EDGE_CREATED");
        return toResponse(saved);
    }

    private void validarConexionNoDuplicada(
            String politicaId,
            String desdeNodoId,
            String hastaNodoId,
            TipoConexionFlujo tipo,
            String condicionEtiqueta
    ) {
        String condNueva = normalizarCondicionEtiqueta(condicionEtiqueta);
        for (ConexionFlujo c : conexionRepository.findByPoliticaId(politicaId)) {
            if (!c.getDesdeNodoId().equals(desdeNodoId) || !c.getHastaNodoId().equals(hastaNodoId)) {
                continue;
            }
            if (c.getTipo() != tipo) {
                continue;
            }
            if (tipo != TipoConexionFlujo.CONDICIONAL) {
                throw new BadRequestException("Ya existe una conexiÃ³n del mismo tipo entre estos nodos.");
            }
            String existente = normalizarCondicionEtiqueta(c.getCondicionEtiqueta());
            if (existente != null && condNueva != null && existente.equalsIgnoreCase(condNueva)) {
                throw new BadRequestException("Ya existe una conexiÃ³n condicional con la misma condiciÃ³n entre estos nodos.");
            }
        }
    }

    private static String normalizarCondicionEtiqueta(String condicionEtiqueta) {
        if (condicionEtiqueta == null) {
            return null;
        }
        String t = condicionEtiqueta.trim();
        return t.isEmpty() ? null : t;
    }

    public List<ConexionResponse> listarConexiones(String politicaId) {
        validarExistePolitica(politicaId);
        return conexionRepository.findByPoliticaId(politicaId).stream().map(this::toResponse).toList();
    }

    private void validarExistePolitica(String politicaId) {
        if (!politicaRepository.existsById(politicaId)) {
            throw new NotFoundException("PolÃ­tica de negocio no encontrada");
        }
    }

    private void validarNodoDePolitica(String politicaId, String nodoId) {
        NodoFlujo nodo = nodoRepository.findById(nodoId)
                .orElseThrow(() -> new BadRequestException("El nodoId no existe: " + nodoId));
        if (!politicaId.equals(nodo.getPoliticaId())) {
            throw new BadRequestException("El nodo no pertenece a la polÃ­tica");
        }
    }

    private PoliticaNegocio obtenerEntidad(String id) {
        return politicaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("PolÃ­tica de negocio no encontrada"));
    }

    private PoliticaResponse toResponse(PoliticaNegocio p) {
        return new PoliticaResponse(
                p.getId(),
                p.getNombre(),
                p.getDescripcion(),
                p.getEstado(),
                p.getCreadorUsuarioId(),
                p.getColaboradoresUsuarioIds(),
                p.getCreatedAt(),
                p.getUpdatedAt(),
                p.getEstadoCambiadoEn(),
                p.getEstadoCambiadoPorUsuarioId(),
                swimlanesParaRespuesta(p),
                p.getVersionWorkflow() == null ? 1L : p.getVersionWorkflow()
        );
    }

    private NodoResponse toResponse(NodoFlujo n) {
        return new NodoResponse(
                n.getId(),
                n.getPoliticaId(),
                n.getTipo(),
                n.getNombre(),
                n.getDescripcion(),
                n.getResponsableUsuarioId(),
                n.getPosX(),
                n.getPosY(),
                n.getLaneId(),
                n.getAreaId(),
                n.getCreatedAt()
        );
    }

    private ConexionResponse toResponse(ConexionFlujo c) {
        return new ConexionResponse(
                c.getId(),
                c.getPoliticaId(),
                c.getDesdeNodoId(),
                c.getHastaNodoId(),
                c.getTipo(),
                c.getCondicionEtiqueta(),
                c.getCreatedAt()
        );
    }

    /**
     * CU9 â€” Asigna el responsable de un nodo de actividad (usuario activo con rol FUNCIONARIO).
     */
    public NodoResponse asignarResponsable(String politicaId, String nodoId, String responsableUsuarioId) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException("Solo se puede editar el flujo cuando la polÃ­tica estÃ¡ en estado EDICION");
        }
        String responsableId = normalizarIdOpcional(responsableUsuarioId);
        if (responsableId == null) {
            throw new BadRequestException("El responsableUsuarioId es obligatorio.");
        }

        NodoFlujo nodo = nodoRepository.findById(nodoId)
                .orElseThrow(() -> new NotFoundException("Nodo no encontrado"));
        if (!politicaId.equals(nodo.getPoliticaId())) {
            throw new BadRequestException("El nodo no pertenece a la polÃ­tica");
        }
        if (nodo.getTipo() != TipoNodoFlujo.ACTIVIDAD) {
            throw new BadRequestException("Solo los nodos de tipo ACTIVIDAD pueden tener responsable asignado.");
        }

        validarResponsableFuncionarioActivo(responsableId);
        nodo.setResponsableUsuarioId(responsableId);
        return toResponse(nodoRepository.save(nodo));
    }

    /**
     * CU7 â€” Actualizar tipo, nombre, descripciÃ³n, responsable y posiciÃ³n del nodo (p. ej. desde el editor visual).
     * Si el tipo pasa a {@link TipoNodoFlujo#INICIO}, se valida que no exista otro INICIO en la misma polÃ­tica.
     * CU9 â€” Al cambiar el tipo fuera de {@link TipoNodoFlujo#ACTIVIDAD} se elimina el responsable; si se asigna uno,
     * debe ser usuario activo con rol FUNCIONARIO.
     */
    public NodoResponse actualizarNodo(String politicaId, String nodoId, NodoUpdateRequest request) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException("Solo se puede editar el flujo cuando la polÃ­tica estÃ¡ en estado EDICION");
        }

        NodoFlujo nodo = nodoRepository.findById(nodoId)
                .orElseThrow(() -> new NotFoundException("Nodo no encontrado"));
        if (!politicaId.equals(nodo.getPoliticaId())) {
            throw new BadRequestException("El nodo no pertenece a la polÃ­tica");
        }

        if (request.tipo() != null) {
            if (request.tipo() == TipoNodoFlujo.INICIO) {
                boolean otroInicio = nodoRepository.findByPoliticaId(politicaId).stream()
                        .anyMatch(x -> x.getTipo() == TipoNodoFlujo.INICIO && !x.getId().equals(nodoId));
                if (otroInicio) {
                    throw new BadRequestException("Solo puede existir un nodo INICIO en el workflow de esta polÃ­tica.");
                }
            }
            nodo.setTipo(request.tipo());
            if (nodo.getTipo() != TipoNodoFlujo.ACTIVIDAD) {
                nodo.setResponsableUsuarioId(null);
            }
        }
        if (request.nombre() != null && !request.nombre().isBlank()) {
            nodo.setNombre(request.nombre().trim());
        }
        if (request.descripcion() != null) {
            nodo.setDescripcion(request.descripcion());
        }
        if (request.responsableUsuarioId() != null) {
            String responsableId = normalizarIdOpcional(request.responsableUsuarioId());
            if (responsableId == null) {
                nodo.setResponsableUsuarioId(null);
            } else {
                if (nodo.getTipo() != TipoNodoFlujo.ACTIVIDAD) {
                    throw new BadRequestException("Solo los nodos de tipo ACTIVIDAD pueden tener responsable asignado.");
                }
                validarResponsableFuncionarioActivo(responsableId);
                nodo.setResponsableUsuarioId(responsableId);
            }
        }
        if (request.posX() != null) {
            nodo.setPosX(request.posX());
        }
        if (request.posY() != null) {
            nodo.setPosY(request.posY());
        }
        if (request.laneId() != null) {
            String lid = normalizarIdOpcional(request.laneId());
            if (lid == null) {
                nodo.setLaneId(null);
            } else {
                validarLaneEnPolitica(politica, lid);
                nodo.setLaneId(lid);
            }
        }
        if (request.areaId() != null) {
            String aid = normalizarIdOpcional(request.areaId());
            if (aid == null) {
                nodo.setAreaId(null);
            } else {
                if (!areaRepository.existsById(aid)) {
                    throw new BadRequestException("El areaId no existe");
                }
                nodo.setAreaId(aid);
            }
        }

        NodoFlujo saved = nodoRepository.save(nodo);
        registrarCambioWorkflow(politicaId, politica.getCreadorUsuarioId(), "NODE_UPDATED", "Se actualizÃ³ el nodo " + saved.getNombre() + ".");
        collabHub.publishGraphChanged(politicaId, "NODE_UPDATED");
        return toResponse(saved);
    }

    public void eliminarNodo(String politicaId, String nodoId) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException("Solo se puede editar el flujo cuando la polÃ­tica estÃ¡ en estado EDICION");
        }

        NodoFlujo nodo = nodoRepository.findById(nodoId)
                .orElseThrow(() -> new NotFoundException("Nodo no encontrado"));
        if (!politicaId.equals(nodo.getPoliticaId())) {
            throw new BadRequestException("El nodo no pertenece a la polÃ­tica");
        }

        // limpiar conexiones que lo referencian (origen/destino)
        List<ConexionFlujo> conexiones = conexionRepository.findByPoliticaId(politicaId);
        List<ConexionFlujo> aEliminar = conexiones.stream()
                .filter(c -> nodoId.equals(c.getDesdeNodoId()) || nodoId.equals(c.getHastaNodoId()))
                .toList();
        if (!aEliminar.isEmpty()) {
            conexionRepository.deleteAll(aEliminar);
        }

        // limpiar formulario del nodo (si existe)
        formularioRepository.findByPoliticaIdAndNodoId(politicaId, nodoId)
                .ifPresent(formularioRepository::delete);

        nodoRepository.deleteById(nodoId);
        registrarCambioWorkflow(politicaId, politica.getCreadorUsuarioId(), "NODE_DELETED", "Se eliminÃ³ el nodo " + nodo.getNombre() + ".");
        collabHub.publishGraphChanged(politicaId, "NODE_DELETED");
    }

    public void eliminarConexion(String politicaId, String conexionId) {
        PoliticaNegocio politica = obtenerEntidad(politicaId);
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException("Solo se puede editar el flujo cuando la polÃ­tica estÃ¡ en estado EDICION");
        }

        ConexionFlujo conexion = conexionRepository.findById(conexionId)
                .orElseThrow(() -> new NotFoundException("ConexiÃ³n no encontrada"));
        if (!politicaId.equals(conexion.getPoliticaId())) {
            throw new BadRequestException("La conexiÃ³n no pertenece a la polÃ­tica");
        }

        conexionRepository.deleteById(conexionId);
        registrarCambioWorkflow(politicaId, politica.getCreadorUsuarioId(), "EDGE_DELETED", "Se eliminÃ³ una conexiÃ³n del flujo.");
        collabHub.publishGraphChanged(politicaId, "EDGE_DELETED");
    }

    private static final String[][] SWIMLANE_DEFAULTS = {
            {"lane-cliente", "Cliente / Solicitante"},
            {"lane-rrhh", "Recursos Humanos"},
            {"lane-finanzas", "Finanzas"},
            {"lane-gerencia", "Gerencia"},
            {"lane-archivo", "Archivo"},
            {"lane-sistema", "Sistema"}
    };

    private List<SwimlaneDto> swimlanesParaRespuesta(PoliticaNegocio p) {
        if (p.getSwimlanes() != null && !p.getSwimlanes().isEmpty()) {
            return p.getSwimlanes().stream()
                    .map(this::swimlaneDefToDto)
                    .sorted(Comparator.comparingInt(SwimlaneDto::orden))
                    .toList();
        }
        return defaultSwimlanesDto();
    }

    private SwimlaneDto swimlaneDefToDto(SwimlaneDef s) {
        TipoSwimlane t = s.getTipo();
        return new SwimlaneDto(
                s.getId(),
                s.getNombre(),
                s.getOrden(),
                t,
                normalizarIdOpcional(s.getReferenciaId()),
                normalizarColorSwimlane(s.getColor()),
                s.isActivo()
        );
    }

    private static List<SwimlaneDto> defaultSwimlanesDto() {
        List<SwimlaneDto> r = new ArrayList<>();
        for (int i = 0; i < SWIMLANE_DEFAULTS.length; i++) {
            TipoSwimlane tipo = i == SWIMLANE_DEFAULTS.length - 1 ? TipoSwimlane.SISTEMA : TipoSwimlane.MANUAL;
            r.add(new SwimlaneDto(SWIMLANE_DEFAULTS[i][0], SWIMLANE_DEFAULTS[i][1], i, tipo, null, null, true));
        }
        return List.copyOf(r);
    }

    private static List<SwimlaneDef> defaultSwimlanesDef() {
        List<SwimlaneDef> r = new ArrayList<>();
        for (int i = 0; i < SWIMLANE_DEFAULTS.length; i++) {
            SwimlaneDef s = new SwimlaneDef();
            s.setId(SWIMLANE_DEFAULTS[i][0]);
            s.setNombre(SWIMLANE_DEFAULTS[i][1]);
            s.setOrden(i);
            s.setTipo(i == SWIMLANE_DEFAULTS.length - 1 ? TipoSwimlane.SISTEMA : TipoSwimlane.MANUAL);
            s.setActivo(true);
            r.add(s);
        }
        return r;
    }

    private List<SwimlaneDef> validarYConvertirSwimlanes(List<SwimlaneDto> dtos) {
        if (dtos.isEmpty()) {
            throw new BadRequestException("La polÃ­tica debe tener al menos un carril definido.");
        }
        Set<String> ids = new HashSet<>();
        for (SwimlaneDto d : dtos) {
            String id = d.id().trim();
            if (!ids.add(id)) {
                throw new BadRequestException("Ids de carril duplicados: " + id);
            }
        }
        List<SwimlaneDef> r = new ArrayList<>();
        for (SwimlaneDto d : dtos) {
            TipoSwimlane tipo = d.tipo() != null ? d.tipo() : TipoSwimlane.MANUAL;
            String ref = normalizarIdOpcional(d.referenciaId());
            validarReferenciaSwimlane(tipo, ref);
            String color = normalizarColorSwimlane(d.color());
            if (color != null && !color.matches("#[0-9A-Fa-f]{3,8}")) {
                throw new BadRequestException("Color de carril invÃ¡lido (use hex, ej. #e2e8f0): " + d.color());
            }
            boolean activo = d.activo() == null || d.activo();
            SwimlaneDef s = new SwimlaneDef();
            s.setId(d.id().trim());
            s.setNombre(d.nombre().trim());
            s.setOrden(d.orden());
            s.setTipo(tipo);
            s.setReferenciaId(ref);
            s.setColor(color);
            s.setActivo(activo);
            r.add(s);
        }
        r.sort(Comparator.comparingInt(SwimlaneDef::getOrden));
        return r;
    }

    private void validarReferenciaSwimlane(TipoSwimlane tipo, String ref) {
        if (ref == null) {
            return;
        }
        if (tipo == TipoSwimlane.AREA) {
            if (!areaRepository.existsById(ref)) {
                throw new BadRequestException("Carril tipo AREA: el areaId (referenciaId) no existe: " + ref);
            }
        } else if (tipo == TipoSwimlane.ACTOR) {
            if (!usuarioRepository.existsById(ref)) {
                throw new BadRequestException("Carril tipo ACTOR: el usuario (referenciaId) no existe: " + ref);
            }
        } else if (tipo == TipoSwimlane.SISTEMA || tipo == TipoSwimlane.MANUAL) {
            // referencia opcional / ignorada
        }
    }

    private static String normalizarColorSwimlane(String color) {
        if (color == null) {
            return null;
        }
        String t = color.trim();
        return t.isEmpty() ? null : t;
    }

    private void validarLaneEnPolitica(PoliticaNegocio politica, String laneId) {
        List<SwimlaneDef> sl = politica.getSwimlanes() == null || politica.getSwimlanes().isEmpty()
                ? defaultSwimlanesDef()
                : politica.getSwimlanes();
        boolean ok = sl.stream().anyMatch(s -> s.getId().equals(laneId));
        if (!ok) {
            throw new BadRequestException("laneId no coincide con ningÃºn carril de la polÃ­tica: " + laneId);
        }
    }

    private static String normalizarDescripcion(String descripcion) {
        if (descripcion == null) {
            return null;
        }
        String t = descripcion.trim();
        return t.isEmpty() ? null : t;
    }

    private static String normalizarIdOpcional(String id) {
        if (id == null) {
            return null;
        }
        String t = id.trim();
        return t.isEmpty() ? null : t;
    }

    private void validarPropietario(PoliticaNegocio politica, String usuarioId) {
        String uid = normalizarIdOpcional(usuarioId);
        if (uid == null) {
            throw new BadRequestException("Debe indicar el usuario propietario.");
        }
        if (!uid.equals(politica.getCreadorUsuarioId())) {
            throw new BadRequestException("Solo el propietario puede gestionar colaboradores.");
        }
    }

    private Usuario validarAdministradorActivo(String usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BadRequestException("El administrador indicado no existe."));
        if (!usuario.esActivo()) {
            throw new BadRequestException("El administrador debe estar activo.");
        }
        Rol rol = rolRepository.findById(usuario.getRolId())
                .orElseThrow(() -> new BadRequestException("Rol del usuario no encontrado."));
        if (!esAdministrador(rol)) {
            throw new BadRequestException("Solo usuarios ADMIN pueden ser colaboradores.");
        }
        return usuario;
    }

    private boolean esAdministrador(Rol rol) {
        String nombreRol = rol.getNombre() == null ? "" : rol.getNombre().trim();
        return "ADMIN".equalsIgnoreCase(nombreRol) || "ADMINISTRADOR".equalsIgnoreCase(nombreRol);
    }

    private void registrarCambioWorkflow(String politicaId, String usuarioId, String accion, String descripcion) {
        String pid = normalizarIdOpcional(politicaId);
        String uid = normalizarIdOpcional(usuarioId);
        if (pid == null || uid == null) {
            return;
        }
        historialEdicionRepository.save(new HistorialEdicionWorkflow(pid, uid, accion, descripcion));
    }
    /** CU9 â€” Responsable de actividad: usuario existente, activo y con rol FUNCIONARIO. */
    private void validarResponsableFuncionarioActivo(String usuarioId) {
        Usuario u = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BadRequestException("El responsableUsuarioId no existe"));
        if (!u.esActivo()) {
            throw new BadRequestException("El usuario responsable debe estar activo.");
        }
        Rol rol = rolRepository.findById(u.getRolId())
                .orElseThrow(() -> new BadRequestException("Rol del usuario no encontrado."));
        String nombreRol = rol.getNombre() == null ? "" : rol.getNombre().trim();
        if (!"FUNCIONARIO".equalsIgnoreCase(nombreRol)) {
            throw new BadRequestException("Solo pueden asignarse como responsables usuarios con rol FUNCIONARIO.");
        }
    }
}



