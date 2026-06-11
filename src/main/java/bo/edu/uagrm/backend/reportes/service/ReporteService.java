package bo.edu.uagrm.backend.reportes.service;

import bo.edu.uagrm.backend.administracion.repository.AreaRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.documental.model.DocumentoTramite;
import bo.edu.uagrm.backend.documental.model.EstadoDocumento;
import bo.edu.uagrm.backend.documental.repository.DocumentoTramiteRepository;
import bo.edu.uagrm.backend.model.Area;
import bo.edu.uagrm.backend.model.Usuario;
import bo.edu.uagrm.backend.reportes.dto.ReporteHistorialItemResponse;
import bo.edu.uagrm.backend.reportes.dto.ReporteResumenResponse;
import bo.edu.uagrm.backend.reportes.dto.ReporteTramiteItemResponse;
import bo.edu.uagrm.backend.reportes.dto.ReporteTramitesRequest;
import bo.edu.uagrm.backend.reportes.dto.ReporteTramitesResponse;
import bo.edu.uagrm.backend.tramite.model.EstadoTramite;
import bo.edu.uagrm.backend.tramite.model.HistorialTramite;
import bo.edu.uagrm.backend.tramite.model.Tramite;
import bo.edu.uagrm.backend.tramite.repository.HistorialTramiteRepository;
import bo.edu.uagrm.backend.tramite.repository.TramiteRepository;
import bo.edu.uagrm.backend.workflow.model.PoliticaNegocio;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import bo.edu.uagrm.backend.workflow.task.model.EstadoTarea;
import bo.edu.uagrm.backend.workflow.task.model.Tarea;
import bo.edu.uagrm.backend.workflow.task.repository.TareaRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ReporteService {

    private final TramiteRepository tramiteRepository;
    private final TareaRepository tareaRepository;
    private final DocumentoTramiteRepository documentoRepository;
    private final PoliticaNegocioRepository politicaRepository;
    private final UsuarioRepository usuarioRepository;
    private final AreaRepository areaRepository;
    private final HistorialTramiteRepository historialRepository;

    public ReporteService(
            TramiteRepository tramiteRepository,
            TareaRepository tareaRepository,
            DocumentoTramiteRepository documentoRepository,
            PoliticaNegocioRepository politicaRepository,
            UsuarioRepository usuarioRepository,
            AreaRepository areaRepository,
            HistorialTramiteRepository historialRepository
    ) {
        this.tramiteRepository = tramiteRepository;
        this.tareaRepository = tareaRepository;
        this.documentoRepository = documentoRepository;
        this.politicaRepository = politicaRepository;
        this.usuarioRepository = usuarioRepository;
        this.areaRepository = areaRepository;
        this.historialRepository = historialRepository;
    }

    public ReporteTramitesResponse generarReporte(ReporteTramitesRequest request) {
        List<ReporteTramiteItemResponse> resultados = construir(request);
        return new ReporteTramitesResponse(resultados.size(), construirResumen(resultados), resultados);
    }

    public String generarCsv(ReporteTramitesRequest request) {
        List<ReporteTramiteItemResponse> items = construir(request);
        StringBuilder csv = new StringBuilder();
        csv.append("tramiteId,codigo,cliente,politica,estado,areaActual,funcionarioActual,fechaInicio,fechaFinalizacion,ultimaActualizacion,ultimaAccion,ultimoUsuario,cantidadDocumentos,observacionResumen\n");
        for (ReporteTramiteItemResponse item : items) {
            csv.append(escape(item.tramiteId())).append(',')
                    .append(escape(item.codigo())).append(',')
                    .append(escape(item.cliente())).append(',')
                    .append(escape(item.politica())).append(',')
                    .append(escape(item.estado())).append(',')
                    .append(escape(item.areaActual())).append(',')
                    .append(escape(item.funcionarioActual())).append(',')
                    .append(escape(item.fechaInicio() == null ? "" : item.fechaInicio().toString())).append(',')
                    .append(escape(item.fechaFinalizacion() == null ? "" : item.fechaFinalizacion().toString())).append(',')
                    .append(escape(item.ultimaActualizacion() == null ? "" : item.ultimaActualizacion().toString())).append(',')
                    .append(escape(item.ultimaAccion())).append(',')
                    .append(escape(item.ultimoUsuario())).append(',')
                    .append(item.cantidadDocumentos()).append(',')
                    .append(escape(item.observacionResumen()))
                    .append('\n');
        }
        return csv.toString();
    }

    private List<ReporteTramiteItemResponse> construir(ReporteTramitesRequest request) {
        List<Tramite> tramites = tramiteRepository.findAll();
        Map<String, PoliticaNegocio> politicas = politicaRepository.findAll().stream()
                .collect(Collectors.toMap(PoliticaNegocio::getId, p -> p));
        Map<String, Usuario> usuarios = usuarioRepository.findAll().stream()
                .collect(Collectors.toMap(Usuario::getId, u -> u));
        Map<String, Area> areas = areaRepository.findAll().stream()
                .collect(Collectors.toMap(Area::getId, a -> a));
        Map<String, List<Tarea>> tareasPorTramite = tareaRepository.findAll().stream()
                .collect(Collectors.groupingBy(t -> t.getTramiteId() == null ? "" : t.getTramiteId()));
        Map<String, Long> documentosPorTramite = documentoRepository.findAll().stream()
                .filter(d -> d.getEstado() != EstadoDocumento.ELIMINADO)
                .collect(Collectors.groupingBy(DocumentoTramite::getTramiteId, Collectors.counting()));

        List<HistorialTramite> historialCompleto = historialRepository.findAll();
        Map<String, Instant> fechaFinalizacion = historialCompleto.stream()
                .filter(h -> "TRAMITE_FINALIZADO".equalsIgnoreCase(h.getAccion()))
                .collect(Collectors.toMap(HistorialTramite::getTramiteId, HistorialTramite::getFecha, (a, b) -> b));
        Map<String, List<HistorialTramite>> historialPorTramite = historialCompleto.stream()
                .collect(Collectors.groupingBy(HistorialTramite::getTramiteId));

        Instant desde = parseInicio(request.fechaInicio());
        Instant hasta = parseFin(request.fechaFin());
        EstadoTramite estadoFiltro = parseEstado(request.estado());
        String textoLibre = normalize(request.textoLibre());

        return tramites.stream()
                .filter(t -> desde == null || !t.getFechaCreacion().isBefore(desde))
                .filter(t -> hasta == null || !t.getFechaCreacion().isAfter(hasta))
                .filter(t -> vacio(request.politicaId()) || Objects.equals(t.getPoliticaId(), request.politicaId()))
                .filter(t -> estadoFiltro == null || t.getEstadoActual() == estadoFiltro)
                .filter(t -> vacio(request.areaId()) || Objects.equals(t.getAreaActualId(), request.areaId()))
                .filter(t -> vacio(request.clienteId()) || Objects.equals(t.getClienteId(), request.clienteId()))
                .filter(t -> matchFuncionario(request.funcionarioId(), tareasPorTramite.getOrDefault(t.getId(), List.of())))
                .filter(t -> matchTextoLibre(
                        textoLibre,
                        t,
                        politicas,
                        usuarios,
                        areas,
                        tareasPorTramite.getOrDefault(t.getId(), List.of()),
                        historialPorTramite.getOrDefault(t.getId(), List.of())
                ))
                .sorted(Comparator.comparing(Tramite::getFechaCreacion).reversed())
                .map(t -> toReporteItem(
                        t,
                        politicas,
                        usuarios,
                        areas,
                        tareasPorTramite.getOrDefault(t.getId(), List.of()),
                        documentosPorTramite.getOrDefault(t.getId(), 0L),
                        fechaFinalizacion.get(t.getId()),
                        historialPorTramite.getOrDefault(t.getId(), List.of())
                ))
                .toList();
    }

    private ReporteTramiteItemResponse toReporteItem(
            Tramite tramite,
            Map<String, PoliticaNegocio> politicas,
            Map<String, Usuario> usuarios,
            Map<String, Area> areas,
            List<Tarea> tareas,
            long cantidadDocumentos,
            Instant fechaFinalizacion,
            List<HistorialTramite> historialOriginal
    ) {
        List<HistorialTramite> historial = historialOriginal.stream()
                .sorted(Comparator.comparing(HistorialTramite::getFecha).reversed())
                .toList();
        HistorialTramite ultimoMovimiento = historial.isEmpty() ? null : historial.getFirst();
        String funcionarioActual = resolverFuncionarioActual(tareas, usuarios);
        String areaActual = resolverAreaNombre(tramite.getAreaActualId(), areas);
        String cliente = resolverUsuarioNombre(tramite.getClienteId(), usuarios);
        String politica = politicas.containsKey(tramite.getPoliticaId())
                ? politicas.get(tramite.getPoliticaId()).getNombre()
                : tramite.getPoliticaId();

        return new ReporteTramiteItemResponse(
                tramite.getId(),
                "TRM-" + tramite.getId().substring(0, Math.min(8, tramite.getId().length())).toUpperCase(Locale.ROOT),
                cliente,
                politica,
                tramite.getEstadoActual().name(),
                areaActual,
                funcionarioActual,
                tramite.getFechaCreacion(),
                fechaFinalizacion,
                cantidadDocumentos,
                resumen(tramite.getObservacionGeneral()),
                ultimoMovimiento == null ? tramite.getFechaCreacion() : ultimoMovimiento.getFecha(),
                ultimoMovimiento == null ? "Sin movimientos" : ultimoMovimiento.getAccion(),
                resolverAreaNombre(ultimoMovimiento == null ? null : ultimoMovimiento.getAreaId(), areas),
                resolverUsuarioNombre(ultimoMovimiento == null ? null : ultimoMovimiento.getUsuarioId(), usuarios),
                historial.stream().limit(12).map(item -> toHistorialItem(item, usuarios, areas)).toList()
        );
    }

    private ReporteResumenResponse construirResumen(List<ReporteTramiteItemResponse> resultados) {
        int totalFinalizados = (int) resultados.stream().filter(item -> "FINALIZADO".equalsIgnoreCase(item.estado())).count();
        int totalEnProceso = (int) resultados.stream()
                .filter(item -> "EN_PROCESO".equalsIgnoreCase(item.estado()) || "INICIADO".equalsIgnoreCase(item.estado()))
                .count();
        int totalObservados = (int) resultados.stream().filter(item -> "OBSERVADO".equalsIgnoreCase(item.estado())).count();
        int totalCancelados = (int) resultados.stream().filter(item -> "CANCELADO".equalsIgnoreCase(item.estado())).count();
        long totalDocumentos = resultados.stream().mapToLong(ReporteTramiteItemResponse::cantidadDocumentos).sum();
        int totalClientesUnicos = (int) resultados.stream()
                .map(ReporteTramiteItemResponse::cliente)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .count();

        return new ReporteResumenResponse(
                resultados.size(),
                totalFinalizados,
                totalEnProceso,
                totalObservados,
                totalCancelados,
                totalDocumentos,
                totalClientesUnicos
        );
    }

    private boolean matchFuncionario(String funcionarioId, List<Tarea> tareas) {
        if (vacio(funcionarioId)) {
            return true;
        }
        return tareas.stream().anyMatch(t -> Objects.equals(t.getAsignadoUsuarioId(), funcionarioId));
    }

    private boolean matchTextoLibre(
            String textoLibre,
            Tramite tramite,
            Map<String, PoliticaNegocio> politicas,
            Map<String, Usuario> usuarios,
            Map<String, Area> areas,
            List<Tarea> tareas,
            List<HistorialTramite> historial
    ) {
        if (vacio(textoLibre)) {
            return true;
        }
        List<String> piezas = new ArrayList<>();
        piezas.add(tramite.getId());
        piezas.add(tramite.getObservacionGeneral());
        piezas.add(tramite.getEstadoActual() == null ? null : tramite.getEstadoActual().name());
        piezas.add(resolverUsuarioNombre(tramite.getClienteId(), usuarios));
        piezas.add(resolverAreaNombre(tramite.getAreaActualId(), areas));
        piezas.add("TRM-" + tramite.getId().substring(0, Math.min(8, tramite.getId().length())).toUpperCase(Locale.ROOT));

        PoliticaNegocio politica = politicas.get(tramite.getPoliticaId());
        piezas.add(politica == null ? null : politica.getNombre());

        tareas.forEach(tarea -> piezas.add(resolverUsuarioNombre(tarea.getAsignadoUsuarioId(), usuarios)));
        historial.forEach(item -> {
            piezas.add(item.getAccion());
            piezas.add(item.getDetalle());
            piezas.add(resolverUsuarioNombre(item.getUsuarioId(), usuarios));
            piezas.add(resolverAreaNombre(item.getAreaId(), areas));
        });

        String corpus = piezas.stream()
                .filter(Objects::nonNull)
                .map(this::normalize)
                .collect(Collectors.joining(" "));
        return corpus.contains(textoLibre);
    }

    private String resolverFuncionarioActual(List<Tarea> tareas, Map<String, Usuario> usuarios) {
        Tarea actual = tareas.stream()
                .filter(t -> t.getEstado() != EstadoTarea.COMPLETADA)
                .max(Comparator.comparing(Tarea::getUpdatedAt))
                .orElseGet(() -> tareas.stream().max(Comparator.comparing(Tarea::getUpdatedAt)).orElse(null));
        if (actual == null || actual.getAsignadoUsuarioId() == null) {
            return "Sin funcionario";
        }
        Usuario usuario = usuarios.get(actual.getAsignadoUsuarioId());
        return usuario == null ? actual.getAsignadoUsuarioId() : usuario.getNombre();
    }

    private ReporteHistorialItemResponse toHistorialItem(HistorialTramite item, Map<String, Usuario> usuarios, Map<String, Area> areas) {
        return new ReporteHistorialItemResponse(
                item.getFecha(),
                item.getAccion(),
                resolverUsuarioNombre(item.getUsuarioId(), usuarios),
                resolverAreaNombre(item.getAreaId(), areas),
                item.getDetalle()
        );
    }

    private String resolverUsuarioNombre(String usuarioId, Map<String, Usuario> usuarios) {
        if (vacio(usuarioId)) {
            return "Sin usuario";
        }
        Usuario usuario = usuarios.get(usuarioId);
        return usuario == null ? usuarioId : usuario.getNombre();
    }

    private String resolverAreaNombre(String areaId, Map<String, Area> areas) {
        if (vacio(areaId)) {
            return "Sin área";
        }
        Area area = areas.get(areaId);
        return area == null ? areaId : area.getNombre();
    }

    private Instant parseInicio(String fecha) {
        if (vacio(fecha)) {
            return null;
        }
        return LocalDate.parse(fecha.trim()).atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    private Instant parseFin(String fecha) {
        if (vacio(fecha)) {
            return null;
        }
        return LocalDate.parse(fecha.trim()).plusDays(1).atStartOfDay().minusNanos(1).toInstant(ZoneOffset.UTC);
    }

    private EstadoTramite parseEstado(String estado) {
        if (vacio(estado)) {
            return null;
        }
        try {
            return EstadoTramite.valueOf(estado.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return null;
        }
    }

    private boolean vacio(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String resumen(String observacion) {
        if (observacion == null || observacion.trim().isEmpty()) {
            return "Sin observación";
        }
        String texto = observacion.trim();
        return texto.length() > 140 ? texto.substring(0, 140) : texto;
    }

    private String escape(String value) {
        String safe = value == null ? "" : value.replace("\"", "\"\"");
        return "\"" + safe + "\"";
    }
}
