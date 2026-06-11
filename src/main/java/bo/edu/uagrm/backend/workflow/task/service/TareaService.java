package bo.edu.uagrm.backend.workflow.task.service;

import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.tramite.model.HistorialTramite;
import bo.edu.uagrm.backend.tramite.repository.HistorialTramiteRepository;
import bo.edu.uagrm.backend.workflow.form.model.ColumnaMatrizFormularioDef;
import bo.edu.uagrm.backend.workflow.form.model.TipoCampoFormulario;
import bo.edu.uagrm.backend.workflow.form.repository.FormularioDefRepository;
import bo.edu.uagrm.backend.workflow.model.EstadoPoliticaNegocio;
import bo.edu.uagrm.backend.workflow.model.NodoFlujo;
import bo.edu.uagrm.backend.workflow.repository.NodoFlujoRepository;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import bo.edu.uagrm.backend.workflow.task.dto.TareaCompletarRequest;
import bo.edu.uagrm.backend.workflow.task.dto.TareaCreateRequest;
import bo.edu.uagrm.backend.workflow.task.dto.TareaGuardarFormularioRequest;
import bo.edu.uagrm.backend.workflow.task.dto.TareaResponse;
import bo.edu.uagrm.backend.workflow.task.model.EstadoTarea;
import bo.edu.uagrm.backend.workflow.task.model.Tarea;
import bo.edu.uagrm.backend.workflow.task.repository.TareaRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TareaService {

    private final TareaRepository tareaRepository;
    private final PoliticaNegocioRepository politicaRepository;
    private final NodoFlujoRepository nodoRepository;
    private final UsuarioRepository usuarioRepository;
    private final FormularioDefRepository formularioRepository;
    private final HistorialTramiteRepository historialRepository;

    public TareaService(
            TareaRepository tareaRepository,
            PoliticaNegocioRepository politicaRepository,
            NodoFlujoRepository nodoRepository,
            UsuarioRepository usuarioRepository,
            FormularioDefRepository formularioRepository,
            HistorialTramiteRepository historialRepository
    ) {
        this.tareaRepository = tareaRepository;
        this.politicaRepository = politicaRepository;
        this.nodoRepository = nodoRepository;
        this.usuarioRepository = usuarioRepository;
        this.formularioRepository = formularioRepository;
        this.historialRepository = historialRepository;
    }

    public TareaResponse crear(String politicaId, TareaCreateRequest request) {
        var politica = politicaRepository.findById(politicaId)
                .orElseThrow(() -> new NotFoundException("Política de negocio no encontrada"));
        if (politica.getEstado() != EstadoPoliticaNegocio.GUARDADO) {
            throw new BadRequestException("Solo se puede crear tareas cuando la política está en estado GUARDADO");
        }

        NodoFlujo nodo = nodoRepository.findById(request.nodoId())
                .orElseThrow(() -> new NotFoundException("Nodo no encontrado"));
        if (!politicaId.equals(nodo.getPoliticaId())) {
            throw new BadRequestException("El nodo no pertenece a la política");
        }

        if (!usuarioRepository.existsById(request.asignadoUsuarioId())) {
            throw new BadRequestException("El asignadoUsuarioId no existe");
        }

        Tarea tarea = new Tarea(politicaId, request.nodoId(), null, request.asignadoUsuarioId());
        return toResponse(tareaRepository.save(tarea));
    }

    public List<TareaResponse> listarPorPolitica(String politicaId) {
        if (!politicaRepository.existsById(politicaId)) {
            throw new NotFoundException("Política de negocio no encontrada");
        }
        return tareaRepository.findByPoliticaId(politicaId).stream().map(this::toResponse).toList();
    }

    public List<TareaResponse> listarPorAsignado(String asignadoUsuarioId, EstadoTarea estado) {
        if (!usuarioRepository.existsById(asignadoUsuarioId)) {
            throw new NotFoundException("Usuario no encontrado");
        }
        List<Tarea> tareas = estado == null
                ? tareaRepository.findByAsignadoUsuarioId(asignadoUsuarioId)
                : tareaRepository.findByAsignadoUsuarioIdAndEstado(asignadoUsuarioId, estado);
        return tareas.stream().map(this::toResponse).toList();
    }

    public TareaResponse completar(String tareaId, String asignadoUsuarioId, TareaCompletarRequest request) {
        Tarea tarea = tareaRepository.findById(tareaId)
                .orElseThrow(() -> new NotFoundException("Tarea no encontrada"));

        validarAsignacion(tarea, asignadoUsuarioId);

        if (tarea.getEstado() == EstadoTarea.COMPLETADA) {
            throw new BadRequestException("La tarea ya está completada");
        }

        Map<String, Object> respuestas = normalizarRespuestas(request.respuestasFormulario());
        validarRespuestasFormulario(
                tarea.getPoliticaId(),
                tarea.getNodoId(),
                respuestas,
                "Debe completar los campos obligatorios antes de finalizar la tarea."
        );

        tarea.setRespuestasFormulario(respuestas);
        tarea.setRegistroTexto(request.registroTexto().trim());
        tarea.completar();

        Tarea saved = tareaRepository.save(tarea);
        registrarHistorial(saved, "TAREA_COMPLETADA", "La tarea se completó, pero no se pudo registrar el historial del trámite");
        return toResponse(saved);
    }

    public TareaResponse guardarFormulario(String tareaId, String asignadoUsuarioId, TareaGuardarFormularioRequest request) {
        Tarea tarea = tareaRepository.findById(tareaId)
                .orElseThrow(() -> new NotFoundException("Tarea no encontrada"));

        validarAsignacion(tarea, asignadoUsuarioId);

        if (tarea.getEstado() == EstadoTarea.COMPLETADA) {
            throw new BadRequestException("La tarea ya está completada");
        }

        Map<String, Object> respuestas = normalizarRespuestas(request == null ? null : request.respuestasFormulario());

        tarea.setRespuestasFormulario(respuestas);
        if (request != null && request.registroTexto() != null) {
            tarea.setRegistroTexto(request.registroTexto().trim());
        }
        if (tarea.getEstado() == EstadoTarea.PENDIENTE) {
            tarea.setEstado(EstadoTarea.EN_PROGRESO);
        }
        tarea.touch();

        Tarea saved = tareaRepository.save(tarea);
        registrarHistorial(saved, "FORMULARIO_GUARDADO", "No se pudo registrar el historial del trámite al guardar el formulario");
        return toResponse(saved);
    }

    private void validarAsignacion(Tarea tarea, String asignadoUsuarioId) {
        if (asignadoUsuarioId != null
                && !asignadoUsuarioId.isBlank()
                && !asignadoUsuarioId.equals(tarea.getAsignadoUsuarioId())) {
            throw new BadRequestException("La tarea no pertenece al usuario actual");
        }
    }

    private Map<String, Object> normalizarRespuestas(Map<String, Object> respuestasFormulario) {
        return respuestasFormulario == null ? new HashMap<>() : new HashMap<>(respuestasFormulario);
    }

    private void validarRespuestasFormulario(String politicaId, String nodoId, Map<String, Object> respuestas, String mensajeGenerico) {
        formularioRepository.findByPoliticaIdAndNodoId(politicaId, nodoId).ifPresent(f -> {
            for (var campo : f.getCampos()) {
                if (!campo.isRequerido()) {
                    continue;
                }
                Object value = respuestas.get(campo.getKey());
                if (valorVacio(value, campo.getTipo(), campo.getColumnas())) {
                    if (mensajeGenerico != null && !mensajeGenerico.isBlank()) {
                        throw new BadRequestException(mensajeGenerico);
                    }
                    throw new BadRequestException("Campo requerido faltante: " + campo.getLabel());
                }
            }
        });
    }

    private boolean valorVacio(Object value, TipoCampoFormulario tipo, List<ColumnaMatrizFormularioDef> columnas) {
        if (value == null) {
            return true;
        }
        if (value instanceof String s) {
            return s.trim().isEmpty();
        }
        if (tipo == TipoCampoFormulario.CHECKBOX && value instanceof Boolean checked) {
            return !checked;
        }
        if (value instanceof List<?> list) {
            if (list.isEmpty()) {
                return true;
            }
            if (tipo == TipoCampoFormulario.MATRIZ && columnas != null && !columnas.isEmpty()) {
                for (Object row : list) {
                    if (!(row instanceof Map<?, ?> rowMap)) {
                        return true;
                    }
                    for (ColumnaMatrizFormularioDef col : columnas) {
                        if (!col.isRequerido()) {
                            continue;
                        }
                        Object cell = rowMap.get(col.getKey());
                        if (cell == null) {
                            return true;
                        }
                        if (cell instanceof String text && text.trim().isEmpty()) {
                            return true;
                        }
                        if (col.getTipo() != null && "BOOLEAN".equals(col.getTipo().name()) && cell instanceof Boolean bool && !bool) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }
        if (tipo == TipoCampoFormulario.ARCHIVO && value instanceof Map<?, ?> map) {
            Object id = map.get("adjuntoId");
            if (id == null) {
                id = map.get("id");
            }
            return id == null || String.valueOf(id).trim().isEmpty();
        }
        return false;
    }

    private void registrarHistorial(Tarea tarea, String accion, String mensajeError) {
        if (tarea.getTramiteId() == null || tarea.getTramiteId().isBlank()) {
            return;
        }
        try {
            historialRepository.save(new HistorialTramite(
                    tarea.getTramiteId(),
                    accion,
                    tarea.getAsignadoUsuarioId(),
                    null,
                    "Tarea: " + tarea.getId() + " · Nodo: " + tarea.getNodoId()
            ));
        } catch (Exception e) {
            throw new BadRequestException(mensajeError);
        }
    }

    private TareaResponse toResponse(Tarea t) {
        return new TareaResponse(
                t.getId(),
                t.getPoliticaId(),
                t.getNodoId(),
                t.getTramiteId(),
                t.getAsignadoUsuarioId(),
                t.getEstado(),
                t.getRespuestasFormulario(),
                t.getRegistroTexto(),
                t.getCreatedAt(),
                t.getUpdatedAt(),
                t.getCompletedAt()
        );
    }
}
