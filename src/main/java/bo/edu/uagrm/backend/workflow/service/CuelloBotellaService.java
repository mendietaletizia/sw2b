package bo.edu.uagrm.backend.workflow.service;

import bo.edu.uagrm.backend.administracion.repository.AreaRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.model.Area;
import bo.edu.uagrm.backend.model.Usuario;
import bo.edu.uagrm.backend.workflow.dto.CuelloBotellaActividadData;
import bo.edu.uagrm.backend.workflow.dto.CuelloBotellaAnalisisItem;
import bo.edu.uagrm.backend.workflow.dto.CuelloBotellaAnalisisRequest;
import bo.edu.uagrm.backend.workflow.dto.CuelloBotellaResponse;
import bo.edu.uagrm.backend.workflow.dto.CuelloBotellaResumenResponse;
import bo.edu.uagrm.backend.workflow.model.NodoFlujo;
import bo.edu.uagrm.backend.workflow.model.PoliticaNegocio;
import bo.edu.uagrm.backend.workflow.model.TipoNodoFlujo;
import bo.edu.uagrm.backend.workflow.repository.NodoFlujoRepository;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import bo.edu.uagrm.backend.workflow.task.model.EstadoTarea;
import bo.edu.uagrm.backend.workflow.task.model.Tarea;
import bo.edu.uagrm.backend.workflow.task.repository.TareaRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class CuelloBotellaService {

    private final PoliticaNegocioRepository politicaRepository;
    private final NodoFlujoRepository nodoRepository;
    private final TareaRepository tareaRepository;
    private final UsuarioRepository usuarioRepository;
    private final AreaRepository areaRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${app.ia.base-url:http://localhost:8000}")
    private String iaBaseUrl;

    public CuelloBotellaService(
            PoliticaNegocioRepository politicaRepository,
            NodoFlujoRepository nodoRepository,
            TareaRepository tareaRepository,
            UsuarioRepository usuarioRepository,
            AreaRepository areaRepository
    ) {
        this.politicaRepository = politicaRepository;
        this.nodoRepository = nodoRepository;
        this.tareaRepository = tareaRepository;
        this.usuarioRepository = usuarioRepository;
        this.areaRepository = areaRepository;
    }

    public CuelloBotellaResponse analizar(String politicaId) {
        List<PoliticaNegocio> politicas = obtenerPoliticas(politicaId);
        List<CuelloBotellaActividadData> actividades = construirDatos(politicas);
        if (actividades.isEmpty()) {
            return new CuelloBotellaResponse(
                    politicaId,
                    nombrePolitica(politicas, politicaId),
                    "No existen datos suficientes para detectar cuellos de botella.",
                    false,
                    new CuelloBotellaResumenResponse(0, 0, 0, 0),
                    List.of()
            );
        }

        Optional<List<CuelloBotellaAnalisisItem>> respuestaIa = llamarIA(politicaId, actividades);
        List<CuelloBotellaAnalisisItem> resultados = respuestaIa.orElseGet(() -> analizarLocal(actividades));

        List<CuelloBotellaAnalisisItem> ordenados = resultados.stream()
                .sorted(Comparator
                        .comparingInt((CuelloBotellaAnalisisItem item) -> prioridadRiesgo(item.riesgo()))
                        .thenComparing(CuelloBotellaAnalisisItem::tareasPendientes, Comparator.reverseOrder())
                        .thenComparing(CuelloBotellaAnalisisItem::tiempoPromedioHoras, Comparator.reverseOrder()))
                .toList();

        int altos = (int) ordenados.stream().filter(item -> "ALTO".equalsIgnoreCase(item.riesgo())).count();
        int medios = (int) ordenados.stream().filter(item -> "MEDIO".equalsIgnoreCase(item.riesgo())).count();
        int detectados = altos + medios;
        String resumen = detectados > 0
                ? "Se detectaron posibles cuellos de botella en " + detectados + " actividad(es)."
                : "No se detectaron cuellos de botella relevantes con los datos actuales.";

        return new CuelloBotellaResponse(
                politicaId,
                nombrePolitica(politicas, politicaId),
                resumen,
                respuestaIa.isPresent(),
                new CuelloBotellaResumenResponse(actividades.size(), detectados, altos, medios),
                ordenados
        );
    }

    private List<PoliticaNegocio> obtenerPoliticas(String politicaId) {
        if (politicaId == null || politicaId.isBlank()) {
            return politicaRepository.findAll();
        }
        PoliticaNegocio politica = politicaRepository.findById(politicaId)
                .orElseThrow(() -> new NotFoundException("Política no encontrada"));
        return List.of(politica);
    }

    private List<CuelloBotellaActividadData> construirDatos(List<PoliticaNegocio> politicas) {
        List<CuelloBotellaActividadData> actividades = new ArrayList<>();
        for (PoliticaNegocio politica : politicas) {
            List<NodoFlujo> nodos = nodoRepository.findByPoliticaId(politica.getId()).stream()
                    .filter(n -> n.getTipo() == TipoNodoFlujo.ACTIVIDAD)
                    .toList();
            Map<String, List<Tarea>> tareasPorNodo = agruparTareasPorNodo(politica.getId());
            for (NodoFlujo nodo : nodos) {
                List<Tarea> tareas = tareasPorNodo.getOrDefault(nodo.getId(), List.of());
                int pendientes = (int) tareas.stream().filter(t -> t.getEstado() != EstadoTarea.COMPLETADA).count();
                int finalizadas = (int) tareas.stream().filter(t -> t.getEstado() == EstadoTarea.COMPLETADA).count();
                double promedio = calcularPromedioHoras(tareas);
                double maximo = calcularMaximoHoras(tareas);
                actividades.add(new CuelloBotellaActividadData(
                        nodo.getId(),
                        politica.getId(),
                        politica.getNombre(),
                        nodo.getNombre(),
                        resolverArea(nodo),
                        resolverResponsable(nodo.getResponsableUsuarioId()),
                        pendientes,
                        promedio,
                        maximo,
                        finalizadas
                ));
            }
        }
        return actividades;
    }

    private Map<String, List<Tarea>> agruparTareasPorNodo(String politicaId) {
        Map<String, List<Tarea>> agrupadas = new HashMap<>();
        for (Tarea tarea : tareaRepository.findByPoliticaId(politicaId)) {
            agrupadas.computeIfAbsent(tarea.getNodoId(), key -> new ArrayList<>()).add(tarea);
        }
        return agrupadas;
    }

    private double calcularPromedioHoras(List<Tarea> tareas) {
        List<Double> valores = tareas.stream()
                .filter(t -> t.getCompletedAt() != null)
                .map(t -> duracionHoras(t.getCreatedAt(), t.getCompletedAt()))
                .toList();
        if (valores.isEmpty()) {
            return 0;
        }
        double suma = valores.stream().mapToDouble(Double::doubleValue).sum();
        return redondear(suma / valores.size());
    }

    private double calcularMaximoHoras(List<Tarea> tareas) {
        double maximo = 0;
        Instant ahora = Instant.now();
        for (Tarea tarea : tareas) {
            Instant fin = tarea.getCompletedAt() != null ? tarea.getCompletedAt() : ahora;
            maximo = Math.max(maximo, duracionHoras(tarea.getCreatedAt(), fin));
        }
        return redondear(maximo);
    }

    private double duracionHoras(Instant inicio, Instant fin) {
        if (inicio == null || fin == null || fin.isBefore(inicio)) {
            return 0;
        }
        return Duration.between(inicio, fin).toMinutes() / 60.0;
    }

    private String resolverArea(NodoFlujo nodo) {
        if (nodo.getAreaId() != null && !nodo.getAreaId().isBlank()) {
            Optional<Area> area = areaRepository.findById(nodo.getAreaId());
            if (area.isPresent()) {
                return area.get().getNombre();
            }
        }
        if (nodo.getResponsableUsuarioId() != null && !nodo.getResponsableUsuarioId().isBlank()) {
            Optional<Usuario> responsable = usuarioRepository.findById(nodo.getResponsableUsuarioId());
            if (responsable.isPresent() && responsable.get().getAreaId() != null) {
                return areaRepository.findById(responsable.get().getAreaId())
                        .map(Area::getNombre)
                        .orElse("Sin área");
            }
        }
        return "Sin área";
    }

    private String resolverResponsable(String usuarioId) {
        if (usuarioId == null || usuarioId.isBlank()) {
            return "Sin responsable";
        }
        return usuarioRepository.findById(usuarioId)
                .map(Usuario::getNombre)
                .orElse("Sin responsable");
    }

    private Optional<List<CuelloBotellaAnalisisItem>> llamarIA(String politicaId, List<CuelloBotellaActividadData> actividades) {
        try {
            CuelloBotellaAnalisisRequest requestBody = new CuelloBotellaAnalisisRequest(politicaId, actividades);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(iaBaseUrl.replaceAll("/+$", "") + "/analizar-cuellos-botella"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(5))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return Optional.empty();
            }
            JsonNode json = objectMapper.readTree(response.body());
            JsonNode resultadosNode = json.path("resultados");
            List<CuelloBotellaAnalisisItem> items = objectMapper.readValue(
                    resultadosNode.traverse(),
                    new TypeReference<List<CuelloBotellaAnalisisItem>>() {}
            );
            return Optional.of(items);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private List<CuelloBotellaAnalisisItem> analizarLocal(List<CuelloBotellaActividadData> actividades) {
        List<CuelloBotellaAnalisisItem> items = new ArrayList<>();
        for (CuelloBotellaActividadData actividad : actividades) {
            String riesgo;
            String motivo;
            String recomendacion;
            if (actividad.tareasPendientes() >= 5 || actividad.tiempoPromedioHoras() >= 48 || actividad.tiempoMaximoHoras() >= 72) {
                riesgo = "ALTO";
                motivo = "Tiene acumulación de tareas o tiempos elevados.";
                recomendacion = "Reasignar responsable, revisar carga del área o dividir la actividad.";
            } else if ((actividad.tareasPendientes() >= 2 && actividad.tareasPendientes() <= 4)
                    || (actividad.tiempoPromedioHoras() >= 24 && actividad.tiempoPromedioHoras() < 48)) {
                riesgo = "MEDIO";
                motivo = "Muestra señales de demora moderada.";
                recomendacion = "Monitorear esta actividad y revisar si necesita apoyo operativo.";
            } else {
                riesgo = "BAJO";
                motivo = "Tiene tiempos y carga dentro de lo esperado.";
                recomendacion = "Mantener seguimiento normal.";
            }
            items.add(new CuelloBotellaAnalisisItem(
                    actividad.nodoId(),
                    actividad.politicaId(),
                    actividad.politicaNombre(),
                    actividad.nombreActividad(),
                    actividad.area(),
                    actividad.responsable(),
                    riesgo,
                    motivo,
                    actividad.tareasPendientes(),
                    actividad.tareasFinalizadas(),
                    redondear(actividad.tiempoPromedioHoras()),
                    redondear(actividad.tiempoMaximoHoras()),
                    recomendacion
            ));
        }
        return items;
    }

    private int prioridadRiesgo(String riesgo) {
        if ("ALTO".equalsIgnoreCase(riesgo)) {
            return 0;
        }
        if ("MEDIO".equalsIgnoreCase(riesgo)) {
            return 1;
        }
        return 2;
    }

    private double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    private String nombrePolitica(List<PoliticaNegocio> politicas, String politicaId) {
        if (politicaId == null || politicaId.isBlank()) {
            return "Todas las políticas";
        }
        return politicas.stream().findFirst().map(PoliticaNegocio::getNombre).orElse("Política");
    }
}
