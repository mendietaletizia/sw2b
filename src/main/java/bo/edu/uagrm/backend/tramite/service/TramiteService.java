package bo.edu.uagrm.backend.tramite.service;

import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.model.Usuario;
import bo.edu.uagrm.backend.tramite.dto.HistorialTramiteResponse;
import bo.edu.uagrm.backend.tramite.dto.TramiteCreateRequest;
import bo.edu.uagrm.backend.tramite.dto.TramiteDetalleResponse;
import bo.edu.uagrm.backend.tramite.dto.TramiteResponse;
import bo.edu.uagrm.backend.tramite.dto.TramiteAvanzarRequest;
import bo.edu.uagrm.backend.tramite.model.AdjuntoTramite;
import bo.edu.uagrm.backend.tramite.model.EstadoTramite;
import bo.edu.uagrm.backend.tramite.model.HistorialTramite;
import bo.edu.uagrm.backend.tramite.model.Tramite;
import bo.edu.uagrm.backend.tramite.repository.HistorialTramiteRepository;
import bo.edu.uagrm.backend.tramite.repository.TramiteRepository;
import bo.edu.uagrm.backend.workflow.model.ConexionFlujo;
import bo.edu.uagrm.backend.workflow.model.EstadoPoliticaNegocio;
import bo.edu.uagrm.backend.workflow.model.NodoFlujo;
import bo.edu.uagrm.backend.workflow.model.TipoConexionFlujo;
import bo.edu.uagrm.backend.workflow.model.TipoNodoFlujo;
import bo.edu.uagrm.backend.workflow.repository.ConexionFlujoRepository;
import bo.edu.uagrm.backend.workflow.repository.NodoFlujoRepository;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import bo.edu.uagrm.backend.workflow.service.WorkflowCondicionEvaluator;
import bo.edu.uagrm.backend.workflow.task.model.Tarea;
import bo.edu.uagrm.backend.workflow.task.model.EstadoTarea;
import bo.edu.uagrm.backend.workflow.task.repository.TareaRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

@Service
public class TramiteService {

    private final TramiteRepository tramiteRepository;
    private final HistorialTramiteRepository historialRepository;
    private final PoliticaNegocioRepository politicaRepository;
    private final NodoFlujoRepository nodoRepository;
    private final ConexionFlujoRepository conexionRepository;
    private final UsuarioRepository usuarioRepository;
    private final TareaRepository tareaRepository;
    private final WorkflowCondicionEvaluator condicionEvaluator = new WorkflowCondicionEvaluator();

    public TramiteService(
            TramiteRepository tramiteRepository,
            HistorialTramiteRepository historialRepository,
            PoliticaNegocioRepository politicaRepository,
            NodoFlujoRepository nodoRepository,
            ConexionFlujoRepository conexionRepository,
            UsuarioRepository usuarioRepository,
            TareaRepository tareaRepository
    ) {
        this.tramiteRepository = tramiteRepository;
        this.historialRepository = historialRepository;
        this.politicaRepository = politicaRepository;
        this.nodoRepository = nodoRepository;
        this.conexionRepository = conexionRepository;
        this.usuarioRepository = usuarioRepository;
        this.tareaRepository = tareaRepository;
    }

    public TramiteResponse crearTramite(TramiteCreateRequest request) {
        if (!usuarioRepository.existsById(request.clienteId())) {
            throw new BadRequestException("El clienteId no existe");
        }

        var politica = politicaRepository.findById(request.politicaId())
                .orElseThrow(() -> new NotFoundException("Política de negocio no encontrada"));
        if (politica.getEstado() != EstadoPoliticaNegocio.GUARDADO) {
            throw new BadRequestException("La política debe estar en estado GUARDADO para crear trámites");
        }

        Tramite tramite = new Tramite(request.politicaId(), request.clienteId(), request.observacionGeneral());
        tramite = tramiteRepository.save(tramite);

        registrarHistorial(tramite.getId(), "TRAMITE_CREADO", request.clienteId(), null, "Trámite creado por el cliente");

        NodoFlujo inicio = obtenerNodoInicio(request.politicaId());
        NodoFlujo primerNodo = obtenerPrimerNodoEjecutable(request.politicaId(), inicio.getId());

        // set nodo/area actual según primer nodo
        tramite.setNodoActualId(primerNodo.getId());
        String areaActualId = resolverAreaPorNodo(primerNodo);
        tramite.setAreaActualId(areaActualId);
        tramite.setEstadoActual(EstadoTramite.EN_PROCESO);
        registrarHistorial(tramite.getId(), "TRAMITE_POSICIONADO", request.clienteId(), areaActualId,
                "Nodo actual: " + primerNodo.getTipo() + " - " + primerNodo.getNombre() + " (" + primerNodo.getId() + ")");

        // CU15: si cae en DECISION, resolver automáticamente antes de continuar
        tramite = resolverDecisionesEnCadena(tramite, null);
        areaActualId = tramite.getAreaActualId();

        // si es ACTIVIDAD, crear primera tarea
        NodoFlujo nodoActual = nodoRepository.findById(tramite.getNodoActualId())
                .orElseThrow(() -> new BadRequestException("Nodo actual no existe"));
        if (nodoActual.getTipo() == TipoNodoFlujo.ACTIVIDAD) {
            String asignadoUsuarioId = nodoActual.getResponsableUsuarioId();
            if (asignadoUsuarioId == null || asignadoUsuarioId.isBlank()) {
                throw new BadRequestException("El primer nodo de ACTIVIDAD no tiene responsable asignado");
            }

            Tarea tarea = new Tarea(tramite.getPoliticaId(), nodoActual.getId(), tramite.getId(), asignadoUsuarioId);
            tareaRepository.save(tarea);

            Usuario asignado = usuarioRepository.findById(asignadoUsuarioId)
                    .orElseThrow(() -> new BadRequestException("El responsableUsuarioId no existe"));
            registrarHistorial(tramite.getId(), "TAREA_CREADA", asignadoUsuarioId, asignado.getAreaId(),
                    "Tarea creada para nodo: " + nodoActual.getNombre() + " (" + nodoActual.getId() + ")");
        }

        tramite = tramiteRepository.save(tramite);
        return toResponse(tramite);
    }

    public List<TramiteResponse> listarPorCliente(String clienteId) {
        if (!usuarioRepository.existsById(clienteId)) {
            throw new NotFoundException("Cliente no encontrado");
        }
        return tramiteRepository.findByClienteId(clienteId).stream()
                .sorted(Comparator.comparing(Tramite::getFechaCreacion).reversed())
                .map(this::toResponse)
                .toList();
    }

    public TramiteDetalleResponse obtenerDetalle(String tramiteId) {
        Tramite t = tramiteRepository.findById(tramiteId)
                .orElseThrow(() -> new NotFoundException("Trámite no encontrado"));
        List<HistorialTramiteResponse> historial = historialRepository.findByTramiteIdOrderByFechaAsc(tramiteId).stream()
                .map(this::toHistorialResponse)
                .toList();
        return new TramiteDetalleResponse(toResponse(t), historial);
    }

    /** CU16: detalle para CLIENTE (si se envía clienteId, debe coincidir con el del trámite). */
    public TramiteDetalleResponse obtenerDetalleCliente(String tramiteId, String clienteId) {
        Tramite t = tramiteRepository.findById(tramiteId)
                .orElseThrow(() -> new NotFoundException("Trámite no encontrado"));
        if (clienteId != null && !clienteId.isBlank() && !clienteId.equals(t.getClienteId())) {
            throw new BadRequestException("Sin permiso para consultar este trámite");
        }
        return obtenerDetalle(tramiteId);
    }

    /** CU16: detalle para FUNCIONARIO (si se envía usuarioId, debe estar relacionado con el trámite). */
    public TramiteDetalleResponse obtenerDetalleFuncionario(String tramiteId, String usuarioId) {
        Tramite t = tramiteRepository.findById(tramiteId)
                .orElseThrow(() -> new NotFoundException("Trámite no encontrado"));

        if (usuarioId != null && !usuarioId.isBlank()) {
            Usuario u = usuarioRepository.findById(usuarioId)
                    .orElseThrow(() -> new BadRequestException("Usuario no encontrado"));

            boolean asignadoEnAlgunaTarea = tareaRepository.findByTramiteId(tramiteId).stream()
                    .anyMatch(x -> usuarioId.equals(x.getAsignadoUsuarioId()));

            boolean enAreaActual = u.getAreaId() != null && u.getAreaId().equals(t.getAreaActualId());

            if (!asignadoEnAlgunaTarea && !enAreaActual) {
                throw new BadRequestException("Sin permiso para consultar este trámite");
            }
        }

        return obtenerDetalle(tramiteId);
    }

    /** CU16: listado admin (filtros opcionales). */
    public List<TramiteResponse> listarAdmin(String clienteId, String politicaId) {
        return tramiteRepository.findAll().stream()
                .filter(t -> clienteId == null || clienteId.isBlank() || clienteId.equals(t.getClienteId()))
                .filter(t -> politicaId == null || politicaId.isBlank() || politicaId.equals(t.getPoliticaId()))
                .sorted(Comparator.comparing(Tramite::getFechaCreacion).reversed())
                .map(this::toResponse)
                .toList();
    }

    public TramiteResponse agregarAdjunto(String tramiteId, String originalName, String contentType, long size, String storagePath, String usuarioId) {
        Tramite t = tramiteRepository.findById(tramiteId)
                .orElseThrow(() -> new NotFoundException("Trámite no encontrado"));

        String adjuntoId = UUID.randomUUID().toString();
        AdjuntoTramite adjunto = new AdjuntoTramite(adjuntoId, originalName, contentType, size, storagePath);
        t.agregarAdjunto(adjunto);
        t = tramiteRepository.save(t);

        registrarHistorial(tramiteId, "ADJUNTO_CARGADO", usuarioId, null, "Adjunto: " + originalName);
        return toResponse(t);
    }

    /**
     * CU14: subir adjunto por funcionario (misma lógica de persistencia/historial).
     * Se expone por un controller separado para la ruta /api/funcionario/tramites.
     */
    public TramiteResponse agregarAdjuntoFuncionario(String tramiteId, String originalName, String contentType, long size, String storagePath, String usuarioId) {
        // Por ahora reutilizamos exactamente la misma lógica de negocio/historial.
        return agregarAdjunto(tramiteId, originalName, contentType, size, storagePath, usuarioId);
    }

    /**
     * CU13: Avanza el trámite desde una ACTIVIDAD al siguiente nodo por conexión SECUENCIAL.
     * Requiere que exista una tarea COMPLETADA para el nodo actual, asignada al usuario solicitante.
     * Si el siguiente nodo es ACTIVIDAD, crea la siguiente tarea.
     */
    public TramiteResponse avanzarDesdeActividad(String tramiteId, TramiteAvanzarRequest request) {
        Tramite t = tramiteRepository.findById(tramiteId)
                .orElseThrow(() -> new NotFoundException("Trámite no encontrado"));

        if (t.getEstadoActual() == EstadoTramite.FINALIZADO) {
            throw new BadRequestException("El trámite ya está finalizado");
        }

        String nodoActualId = t.getNodoActualId();
        if (nodoActualId == null || nodoActualId.isBlank()) {
            throw new BadRequestException("El trámite no tiene nodoActualId");
        }

        NodoFlujo nodoActual = nodoRepository.findById(nodoActualId)
                .orElseThrow(() -> new BadRequestException("Nodo actual no existe"));

        if (!t.getPoliticaId().equals(nodoActual.getPoliticaId())) {
            throw new BadRequestException("El nodo actual no pertenece a la política del trámite");
        }

        if (nodoActual.getTipo() != TipoNodoFlujo.ACTIVIDAD) {
            throw new BadRequestException("Solo se puede avanzar desde una ACTIVIDAD");
        }

        // Validar tarea completada y perteneciente al usuario solicitante
        Tarea tarea = tareaRepository.findById(request.tareaId())
                .orElseThrow(() -> new NotFoundException("Tarea no encontrada"));

        if (tarea.getEstado() != EstadoTarea.COMPLETADA) {
            throw new BadRequestException("La tarea aún no está completada");
        }
        if (!tramiteId.equals(tarea.getTramiteId())) {
            throw new BadRequestException("La tarea no pertenece al trámite");
        }
        if (!nodoActualId.equals(tarea.getNodoId())) {
            throw new BadRequestException("La tarea no corresponde al nodo actual del trámite");
        }
        if (!request.usuarioId().equals(tarea.getAsignadoUsuarioId())) {
            throw new BadRequestException("La tarea no pertenece al usuario actual");
        }

        // Encontrar la salida SECUENCIAL (para CU13: flujo lineal)
        List<ConexionFlujo> conexiones = conexionRepository.findByPoliticaId(t.getPoliticaId());
        Optional<ConexionFlujo> salida = conexiones.stream()
                .filter(c -> c.getTipo() == TipoConexionFlujo.SECUENCIAL)
                .filter(c -> nodoActualId.equals(c.getDesdeNodoId()))
                .findFirst();

        if (salida.isEmpty()) {
            throw new BadRequestException("El nodo actual no tiene conexión SECUENCIAL de salida");
        }

        String siguienteNodoId = salida.get().getHastaNodoId();
        NodoFlujo siguiente = nodoRepository.findById(siguienteNodoId)
                .orElseThrow(() -> new BadRequestException("Nodo destino no existe"));
        if (!t.getPoliticaId().equals(siguiente.getPoliticaId())) {
            throw new BadRequestException("El nodo destino no pertenece a la política");
        }

        // Mover posición
        t.setNodoActualId(siguiente.getId());
        String nuevaAreaId = resolverAreaPorNodo(siguiente);
        t.setAreaActualId(nuevaAreaId);

        String obs = request.observacion() == null ? null : request.observacion().trim();
        registrarHistorial(
                t.getId(),
                "TRAMITE_AVANZADO",
                request.usuarioId(),
                nuevaAreaId,
                "Origen: " + nodoActual.getTipo() + " - " + nodoActual.getNombre() + " (" + nodoActual.getId() + ")"
                        + " → Destino: " + siguiente.getTipo() + " - " + siguiente.getNombre() + " (" + siguiente.getId() + ")"
                        + (obs == null || obs.isBlank() ? "" : " · " + obs)
        );

        // Si llega a FIN, finalizar trámite.
        if (siguiente.getTipo() == TipoNodoFlujo.FIN) {
            t.setEstadoActual(EstadoTramite.FINALIZADO);
            registrarHistorial(
                    t.getId(),
                    "TRAMITE_FINALIZADO",
                    request.usuarioId(),
                    nuevaAreaId,
                    "Trámite finalizado"
            );
        }

        // Si el siguiente es ACTIVIDAD, crear tarea de la nueva actividad
        if (siguiente.getTipo() == TipoNodoFlujo.ACTIVIDAD) {
            String asignadoUsuarioId = siguiente.getResponsableUsuarioId();
            if (asignadoUsuarioId == null || asignadoUsuarioId.isBlank()) {
                throw new BadRequestException("El nodo de ACTIVIDAD destino no tiene responsable asignado");
            }

            Tarea nueva = new Tarea(t.getPoliticaId(), siguiente.getId(), t.getId(), asignadoUsuarioId);
            tareaRepository.save(nueva);

            Usuario asignado = usuarioRepository.findById(asignadoUsuarioId)
                    .orElseThrow(() -> new BadRequestException("El responsableUsuarioId no existe"));
            registrarHistorial(
                    t.getId(),
                    "TAREA_CREADA",
                    asignadoUsuarioId,
                    asignado.getAreaId(),
                    "Tarea creada para nodo: " + siguiente.getNombre() + " (" + siguiente.getId() + ")"
            );
        }

        // CU15: si cae en DECISION, resolver automáticamente (y crear tarea si termina en ACTIVIDAD)
        t = resolverDecisionesEnCadena(t, request.usuarioId());

        t = tramiteRepository.save(t);
        return toResponse(t);
    }

    /**
     * Endpoint/uso interno CU15: reintenta resolver decisión cuando el trámite está posicionado en DECISION.
     */
    public TramiteResponse evaluarDecision(String tramiteId, String usuarioId) {
        Tramite t = tramiteRepository.findById(tramiteId)
                .orElseThrow(() -> new NotFoundException("Trámite no encontrado"));
        t = resolverDecisionesEnCadena(t, usuarioId);
        t = tramiteRepository.save(t);
        return toResponse(t);
    }

    /**
     * Resuelve nodos DECISION en cadena (conexiones CONDICIONALES) hasta llegar a un nodo no-DECISION.
     * Si no hay condición que cumpla, lanza error y deja el trámite en DECISION.
     */
    private Tramite resolverDecisionesEnCadena(Tramite t, String usuarioId) {
        int guard = 0;
        while (guard++ < 20) {
            String nodoId = t.getNodoActualId();
            if (nodoId == null || nodoId.isBlank()) return t;

            NodoFlujo actual = nodoRepository.findById(nodoId)
                    .orElseThrow(() -> new BadRequestException("Nodo actual no existe"));
            if (actual.getTipo() != TipoNodoFlujo.DECISION) return t;

            List<ConexionFlujo> conexiones = conexionRepository.findByPoliticaId(t.getPoliticaId()).stream()
                    .filter(c -> c.getTipo() == TipoConexionFlujo.CONDICIONAL)
                    .filter(c -> nodoId.equals(c.getDesdeNodoId()))
                    .toList();
            if (conexiones.isEmpty()) {
                throw new BadRequestException("El nodo DECISION no tiene conexiones CONDICIONALES de salida");
            }

            Map<String, Object> facts = obtenerFactsParaDecision(t.getId());

            ConexionFlujo elegida = null;
            ConexionFlujo fallback = null;
            for (ConexionFlujo c : conexiones) {
                String cond = c.getCondicionEtiqueta();
                if (cond != null) {
                    String u = cond.trim().toUpperCase();
                    if (u.equals("DEFAULT") || u.equals("ELSE")) {
                        if (fallback == null) fallback = c;
                        continue;
                    }
                }
                if (condicionEvaluator.matches(cond, facts)) {
                    elegida = c;
                    break;
                }
            }
            if (elegida == null) elegida = fallback;
            if (elegida == null) {
                throw new BadRequestException("Ninguna condición coincide para el nodo DECISION");
            }

            NodoFlujo siguiente = nodoRepository.findById(elegida.getHastaNodoId())
                    .orElseThrow(() -> new BadRequestException("Nodo destino no existe"));
            if (!t.getPoliticaId().equals(siguiente.getPoliticaId())) {
                throw new BadRequestException("El nodo destino no pertenece a la política");
            }

            // mover
            t.setNodoActualId(siguiente.getId());
            String area = resolverAreaPorNodo(siguiente);
            t.setAreaActualId(area);

            registrarHistorial(
                    t.getId(),
                    "DECISION_EVALUADA",
                    usuarioId,
                    area,
                    "DECISION: " + actual.getNombre() + " (" + actual.getId() + ")"
                            + " · condición: " + (elegida.getCondicionEtiqueta() == null ? "-" : elegida.getCondicionEtiqueta())
                            + " · destino: " + siguiente.getTipo() + " - " + siguiente.getNombre() + " (" + siguiente.getId() + ")"
            );

            // crear tarea si cae en actividad
            if (siguiente.getTipo() == TipoNodoFlujo.ACTIVIDAD) {
                String asignadoUsuarioId = siguiente.getResponsableUsuarioId();
                if (asignadoUsuarioId == null || asignadoUsuarioId.isBlank()) {
                    throw new BadRequestException("El nodo de ACTIVIDAD destino no tiene responsable asignado");
                }
                Tarea nueva = new Tarea(t.getPoliticaId(), siguiente.getId(), t.getId(), asignadoUsuarioId);
                tareaRepository.save(nueva);

                Usuario asignado = usuarioRepository.findById(asignadoUsuarioId)
                        .orElseThrow(() -> new BadRequestException("El responsableUsuarioId no existe"));
                registrarHistorial(
                        t.getId(),
                        "TAREA_CREADA",
                        asignadoUsuarioId,
                        asignado.getAreaId(),
                        "Tarea creada para nodo: " + siguiente.getNombre() + " (" + siguiente.getId() + ")"
                );
            }

            // finalizar si llega a FIN
            if (siguiente.getTipo() == TipoNodoFlujo.FIN) {
                t.setEstadoActual(EstadoTramite.FINALIZADO);
                registrarHistorial(
                        t.getId(),
                        "TRAMITE_FINALIZADO",
                        usuarioId,
                        area,
                        "Trámite finalizado"
                );
            }
        }
        throw new BadRequestException("Cadena de decisiones demasiado larga (posible loop)");
    }

    private Map<String, Object> obtenerFactsParaDecision(String tramiteId) {
        // Hecho: usamos el último mapa de respuestas de la última tarea COMPLETADA del trámite.
        // Si no hay, facts vacío.
        List<Tarea> tareas = tareaRepository.findByTramiteId(tramiteId);
        Tarea last = tareas.stream()
                .filter(x -> x.getCompletedAt() != null)
                .max(Comparator.comparing(Tarea::getCompletedAt))
                .orElse(null);
        if (last == null || last.getRespuestasFormulario() == null) return new HashMap<>();
        return last.getRespuestasFormulario();
    }

    private NodoFlujo obtenerNodoInicio(String politicaId) {
        return nodoRepository.findByPoliticaId(politicaId).stream()
                .filter(n -> n.getTipo() == TipoNodoFlujo.INICIO)
                .findFirst()
                .orElseThrow(() -> new BadRequestException("La política no tiene nodo INICIO"));
    }

    private NodoFlujo obtenerPrimerNodoEjecutable(String politicaId, String inicioNodoId) {
        List<ConexionFlujo> conexiones = conexionRepository.findByPoliticaId(politicaId);
        Optional<ConexionFlujo> salidaInicio = conexiones.stream()
                .filter(c -> c.getTipo() == TipoConexionFlujo.SECUENCIAL)
                .filter(c -> inicioNodoId.equals(c.getDesdeNodoId()))
                .findFirst();

        if (salidaInicio.isEmpty()) {
            throw new BadRequestException("El nodo INICIO no tiene conexión SECUENCIAL de salida");
        }

        String siguienteNodoId = salidaInicio.get().getHastaNodoId();
        NodoFlujo siguiente = nodoRepository.findById(siguienteNodoId)
                .orElseThrow(() -> new BadRequestException("Nodo destino no existe"));

        if (!politicaId.equals(siguiente.getPoliticaId())) {
            throw new BadRequestException("El nodo destino no pertenece a la política");
        }

        // Para el bloque 1: asumimos que el primer nodo tras INICIO es ejecutable (ACTIVIDAD/DECISION/FIN)
        return siguiente;
    }

    private String resolverAreaPorNodo(NodoFlujo nodo) {
        if (nodo.getTipo() != TipoNodoFlujo.ACTIVIDAD) {
            return null;
        }
        String responsableId = nodo.getResponsableUsuarioId();
        if (responsableId == null || responsableId.isBlank()) {
            return null;
        }
        return usuarioRepository.findById(responsableId).map(Usuario::getAreaId).orElse(null);
    }

    private TramiteResponse toResponse(Tramite t) {
        String politicaNombre = politicaRepository.findById(t.getPoliticaId()).map(p -> p.getNombre()).orElse(t.getPoliticaId());
        Instant ultimaActualizacion = historialRepository.findByTramiteIdOrderByFechaAsc(t.getId()).stream()
                .map(HistorialTramite::getFecha)
                .max(Comparator.naturalOrder())
                .orElse(t.getFechaCreacion());
        return new TramiteResponse(
                t.getId(),
                t.getPoliticaId(),
                politicaNombre,
                t.getClienteId(),
                t.getEstadoActual(),
                t.getAreaActualId(),
                t.getNodoActualId(),
                t.getFechaCreacion(),
                ultimaActualizacion,
                t.getObservacionGeneral(),
                t.getAdjuntos()
        );
    }

    private HistorialTramiteResponse toHistorialResponse(HistorialTramite h) {
        return new HistorialTramiteResponse(h.getId(), h.getTramiteId(), h.getFecha(), h.getAccion(), h.getUsuarioId(), h.getAreaId(), h.getDetalle());
    }

    private void registrarHistorial(String tramiteId, String accion, String usuarioId, String areaId, String detalle) {
        try {
            historialRepository.save(new HistorialTramite(tramiteId, accion, usuarioId, areaId, detalle));
        } catch (Exception e) {
            // CU17: si falla el historial, preferimos fallar la operación para no perder trazabilidad.
            throw new BadRequestException("No se pudo registrar historial del trámite: " + accion);
        }
    }
}

