package bo.edu.uagrm.backend.metricas.service;

import bo.edu.uagrm.backend.administracion.repository.AreaRepository;
import bo.edu.uagrm.backend.administracion.repository.RolRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.documental.model.EstadoDocumento;
import bo.edu.uagrm.backend.documental.model.DocumentoTramite;
import bo.edu.uagrm.backend.documental.repository.DocumentoTramiteRepository;
import bo.edu.uagrm.backend.metricas.dto.DashboardMetricasResponse;
import bo.edu.uagrm.backend.metricas.dto.IndicadorAreaResponse;
import bo.edu.uagrm.backend.metricas.dto.IndicadorFuncionarioResponse;
import bo.edu.uagrm.backend.metricas.dto.IndicadorPoliticaResponse;
import bo.edu.uagrm.backend.model.Area;
import bo.edu.uagrm.backend.model.Rol;
import bo.edu.uagrm.backend.model.Usuario;
import bo.edu.uagrm.backend.tramite.model.EstadoTramite;
import bo.edu.uagrm.backend.tramite.model.Tramite;
import bo.edu.uagrm.backend.tramite.repository.TramiteRepository;
import bo.edu.uagrm.backend.workflow.dto.CuelloBotellaAnalisisItem;
import bo.edu.uagrm.backend.workflow.model.EstadoPoliticaNegocio;
import bo.edu.uagrm.backend.workflow.model.PoliticaNegocio;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import bo.edu.uagrm.backend.workflow.service.CuelloBotellaService;
import bo.edu.uagrm.backend.workflow.task.model.EstadoTarea;
import bo.edu.uagrm.backend.workflow.task.model.Tarea;
import bo.edu.uagrm.backend.workflow.task.repository.TareaRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MetricasService {

    private final TramiteRepository tramiteRepository;
    private final TareaRepository tareaRepository;
    private final DocumentoTramiteRepository documentoRepository;
    private final PoliticaNegocioRepository politicaRepository;
    private final AreaRepository areaRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final CuelloBotellaService cuelloBotellaService;

    public MetricasService(
            TramiteRepository tramiteRepository,
            TareaRepository tareaRepository,
            DocumentoTramiteRepository documentoRepository,
            PoliticaNegocioRepository politicaRepository,
            AreaRepository areaRepository,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            CuelloBotellaService cuelloBotellaService
    ) {
        this.tramiteRepository = tramiteRepository;
        this.tareaRepository = tareaRepository;
        this.documentoRepository = documentoRepository;
        this.politicaRepository = politicaRepository;
        this.areaRepository = areaRepository;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.cuelloBotellaService = cuelloBotellaService;
    }

    public DashboardMetricasResponse dashboard() {
        List<Tramite> tramites = tramiteRepository.findAll();
        List<Tarea> tareas = tareaRepository.findAll();
        List<DocumentoTramite> documentos = documentosActivos();
        long politicasGuardadas = politicaRepository.findAll().stream()
                .filter(p -> p.getEstado() == EstadoPoliticaNegocio.GUARDADO)
                .count();
        long cuellos = contarCuellos();

        return new DashboardMetricasResponse(
                tramites.size(),
                tramites.stream().filter(t -> t.getEstadoActual() == EstadoTramite.INICIADO).count(),
                tramites.stream().filter(t -> t.getEstadoActual() == EstadoTramite.EN_PROCESO).count(),
                tramites.stream().filter(t -> t.getEstadoActual() == EstadoTramite.OBSERVADO).count(),
                tramites.stream().filter(t -> t.getEstadoActual() == EstadoTramite.FINALIZADO).count(),
                tramites.stream().filter(t -> t.getEstadoActual() == EstadoTramite.CANCELADO).count(),
                tareas.stream().filter(t -> t.getEstado() == EstadoTarea.PENDIENTE || t.getEstado() == EstadoTarea.EN_PROGRESO).count(),
                tareas.stream().filter(t -> t.getEstado() == EstadoTarea.COMPLETADA).count(),
                documentos.size(),
                politicasGuardadas,
                promedioHoras(tareas),
                cuellos
        );
    }

    public List<IndicadorAreaResponse> porArea() {
        List<Tarea> tareas = tareaRepository.findAll();
        List<Tramite> tramites = tramiteRepository.findAll();
        Map<String, Area> areas = areaRepository.findAll().stream().collect(Collectors.toMap(Area::getId, a -> a));

        List<IndicadorAreaResponse> out = new ArrayList<>();
        for (Area area : areas.values()) {
            List<Tarea> tareasArea = tareas.stream()
                    .filter(t -> Objects.equals(usuarioAreaId(t.getAsignadoUsuarioId()), area.getId()))
                    .toList();
            long pendientes = tareasArea.stream().filter(t -> t.getEstado() == EstadoTarea.PENDIENTE || t.getEstado() == EstadoTarea.EN_PROGRESO).count();
            long completadas = tareasArea.stream().filter(t -> t.getEstado() == EstadoTarea.COMPLETADA).count();
            long tramitesEnProceso = tramites.stream()
                    .filter(t -> t.getEstadoActual() == EstadoTramite.EN_PROCESO)
                    .filter(t -> Objects.equals(t.getAreaActualId(), area.getId()))
                    .count();
            double promedio = promedioHoras(tareasArea);
            out.add(new IndicadorAreaResponse(
                    area.getId(),
                    area.getNombre(),
                    pendientes,
                    completadas,
                    tramitesEnProceso,
                    promedio,
                    riesgo(pendientes, promedio)
            ));
        }
        return out.stream().sorted(Comparator.comparing(IndicadorAreaResponse::area)).toList();
    }

    public List<IndicadorPoliticaResponse> porPolitica() {
        List<Tramite> tramites = tramiteRepository.findAll();
        List<Tarea> tareas = tareaRepository.findAll();
        Map<String, Long> documentosPorPolitica = documentosActivos().stream()
                .collect(Collectors.groupingBy(DocumentoTramite::getPoliticaId, Collectors.counting()));

        return politicaRepository.findAll().stream()
                .map(politica -> {
                    List<Tramite> tramitesPolitica = tramites.stream()
                            .filter(t -> Objects.equals(t.getPoliticaId(), politica.getId()))
                            .toList();
                    List<Tarea> tareasPolitica = tareas.stream()
                            .filter(t -> Objects.equals(t.getPoliticaId(), politica.getId()))
                            .toList();
                    long iniciados = tramitesPolitica.stream().filter(t -> t.getEstadoActual() == EstadoTramite.INICIADO).count();
                    long finalizados = tramitesPolitica.stream().filter(t -> t.getEstadoActual() == EstadoTramite.FINALIZADO).count();
                    long enProceso = tramitesPolitica.stream().filter(t -> t.getEstadoActual() == EstadoTramite.EN_PROCESO).count();
                    long total = tramitesPolitica.size();
                    double porcentaje = total == 0 ? 0 : redondear((finalizados * 100.0) / total);
                    return new IndicadorPoliticaResponse(
                            politica.getId(),
                            politica.getNombre(),
                            iniciados,
                            finalizados,
                            enProceso,
                            promedioHoras(tareasPolitica),
                            documentosPorPolitica.getOrDefault(politica.getId(), 0L),
                            porcentaje
                    );
                })
                .sorted(Comparator.comparing(IndicadorPoliticaResponse::politica))
                .toList();
    }

    public List<IndicadorFuncionarioResponse> porFuncionario() {
        List<Tarea> tareas = tareaRepository.findAll();
        return usuarioRepository.findAll().stream()
                .filter(Usuario::esActivo)
                .filter(this::esFuncionario)
                .map(usuario -> {
                    List<Tarea> tareasUsuario = tareas.stream()
                            .filter(t -> Objects.equals(t.getAsignadoUsuarioId(), usuario.getId()))
                            .toList();
                    long pendientes = tareasUsuario.stream().filter(t -> t.getEstado() == EstadoTarea.PENDIENTE || t.getEstado() == EstadoTarea.EN_PROGRESO).count();
                    long completadas = tareasUsuario.stream().filter(t -> t.getEstado() == EstadoTarea.COMPLETADA).count();
                    double promedio = promedioHoras(tareasUsuario);
                    return new IndicadorFuncionarioResponse(
                            usuario.getId(),
                            usuario.getNombre(),
                            nombreArea(usuario.getAreaId()),
                            pendientes,
                            completadas,
                            promedio,
                            cargaTrabajo(pendientes),
                            riesgo(pendientes, promedio)
                    );
                })
                .sorted(Comparator.comparing(IndicadorFuncionarioResponse::funcionario))
                .toList();
    }

    private boolean esFuncionario(Usuario usuario) {
        if (usuario.getRolId() == null) {
            return false;
        }
        return rolRepository.findById(usuario.getRolId())
                .map(Rol::getNombre)
                .map(nombre -> "FUNCIONARIO".equalsIgnoreCase(nombre == null ? "" : nombre.trim()))
                .orElse(false);
    }

    private String usuarioAreaId(String usuarioId) {
        if (usuarioId == null || usuarioId.isBlank()) {
            return null;
        }
        return usuarioRepository.findById(usuarioId).map(Usuario::getAreaId).orElse(null);
    }

    private String nombreArea(String areaId) {
        if (areaId == null || areaId.isBlank()) {
            return "Sin área";
        }
        return areaRepository.findById(areaId).map(Area::getNombre).orElse("Sin área");
    }

    private long contarCuellos() {
        try {
            return cuelloBotellaService.analizar(null).resultados().stream()
                    .map(CuelloBotellaAnalisisItem::riesgo)
                    .filter(r -> "ALTO".equalsIgnoreCase(r) || "MEDIO".equalsIgnoreCase(r))
                    .count();
        } catch (Exception ignored) {
            return 0;
        }
    }

    private List<DocumentoTramite> documentosActivos() {
        return documentoRepository.findAll().stream()
                .filter(d -> d.getEstado() != EstadoDocumento.ELIMINADO)
                .toList();
    }

    private double promedioHoras(List<Tarea> tareas) {
        List<Double> duraciones = tareas.stream()
                .map(this::duracionHoras)
                .filter(Objects::nonNull)
                .toList();
        if (duraciones.isEmpty()) {
            return 0;
        }
        return redondear(duraciones.stream().mapToDouble(Double::doubleValue).average().orElse(0));
    }

    private Double duracionHoras(Tarea tarea) {
        Instant inicio = tarea.getCreatedAt();
        Instant fin = tarea.getCompletedAt();
        if (inicio == null || fin == null || fin.isBefore(inicio)) {
            return null;
        }
        return Duration.between(inicio, fin).toMinutes() / 60.0;
    }

    private String riesgo(long pendientes, double promedioHoras) {
        if (pendientes >= 5 || promedioHoras >= 48) {
            return "ALTO";
        }
        if (pendientes >= 2 || promedioHoras >= 24) {
            return "MEDIO";
        }
        return "BAJO";
    }

    private String cargaTrabajo(long pendientes) {
        if (pendientes >= 5) {
            return "ALTA";
        }
        if (pendientes >= 2) {
            return "MEDIA";
        }
        return "BAJA";
    }

    private double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
