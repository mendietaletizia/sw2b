package bo.edu.uagrm.backend.ia.service;

import bo.edu.uagrm.backend.documental.dto.DocumentoResponse;
import bo.edu.uagrm.backend.documental.service.DocumentoService;
import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.ia.dto.*;
import bo.edu.uagrm.backend.workflow.form.model.TipoCampoFormulario;
import bo.edu.uagrm.backend.workflow.model.TipoConexionFlujo;
import bo.edu.uagrm.backend.workflow.model.EstadoPoliticaNegocio;
import bo.edu.uagrm.backend.workflow.model.PoliticaNegocio;
import bo.edu.uagrm.backend.workflow.model.TipoNodoFlujo;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.time.Duration;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class IaService {

    private final PoliticaNegocioRepository politicaRepository;
    private final DocumentoService documentoService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${app.ia.base-url:http://localhost:8000}")
    private String iaBaseUrl;

    public IaService(PoliticaNegocioRepository politicaRepository, DocumentoService documentoService) {
        this.politicaRepository = politicaRepository;
        this.documentoService = documentoService;
    }

    public SugerirPoliticaIaResponse sugerirPolitica(SugerirPoliticaIaRequest request) {
        String texto = textoObligatorio(request.texto(), "Debe ingresar una descripción.");
        List<PoliticaIaLite> politicas = cargarPoliticasComparables(request.politicas());
        SugerirPoliticaIaRequest payload = new SugerirPoliticaIaRequest(texto, politicas);
        return post("/ia/sugerir-politica", payload, SugerirPoliticaIaResponse.class)
                .orElseGet(() -> sugerirPoliticaLocal(texto, politicas, "No se pudo conectar con el servicio de IA. Se usará análisis local."));
    }

    public ExtraerDatosIaResponse extraerDatos(ExtraerDatosIaRequest request) {
        String texto = textoObligatorio(request.texto(), "Debe ingresar texto para analizar.");
        return post("/ia/extraer-datos", new ExtraerDatosIaRequest(texto), ExtraerDatosIaResponse.class)
                .orElseGet(() -> extraerDatosLocal(texto, "No se pudo conectar con el servicio de IA. Se usará análisis local."));
    }

    public SugerirFormularioIaResponse sugerirFormulario(SugerirFormularioIaRequest request) {
        String actividad = textoObligatorio(request.actividad(), "La actividad es obligatoria.");
        SugerirFormularioIaRequest payload = new SugerirFormularioIaRequest(actividad, textoOpcional(request.descripcion()));
        return post("/ia/sugerir-formulario", payload, SugerirFormularioIaResponse.class)
                .orElseGet(() -> sugerirFormularioLocal(actividad, request.descripcion(), "No se pudo conectar con el servicio de IA. Se usará análisis local."));
    }

    public AnalizarDocumentoIaResponse analizarDocumento(AnalizarDocumentoIaRequest request) {
        if (request.documentoId() == null || request.documentoId().isBlank()) {
            throw new BadRequestException("El documentoId es obligatorio.");
        }
        if (request.usuarioId() == null || request.usuarioId().isBlank()) {
            throw new BadRequestException("El usuarioId es obligatorio.");
        }
        DocumentoResponse documento = documentoService.obtenerDetalle(request.documentoId(), request.usuarioId());
        String texto = textoOpcional(request.texto());
        if (texto == null) {
            texto = textoOpcional(documento.observacion());
        }
        if (texto == null) {
            throw new BadRequestException("No hay texto disponible para analizar. Puede agregar una descripción manual del documento.");
        }
        AnalizarDocumentoIaRequest payload = new AnalizarDocumentoIaRequest(
                request.documentoId(),
                request.usuarioId(),
                request.nombreArchivo() != null ? request.nombreArchivo() : documento.nombreOriginal(),
                texto
        );
        return post("/ia/analizar-documento-texto", payload, AnalizarDocumentoIaResponse.class)
                .orElseGet(() -> analizarDocumentoLocal(payload.texto(), payload.nombreArchivo(), "No se pudo conectar con el servicio de IA. Se usará análisis local."));
    }

    public GenerarDiagramaActividadesIaResponse generarDiagramaActividades(GenerarDiagramaActividadesIaRequest request) {
        String texto = textoObligatorio(request.texto(), "Debe ingresar una descripción del flujo.");
        GenerarDiagramaActividadesIaRequest payload = new GenerarDiagramaActividadesIaRequest(
                texto,
                textoOpcional(request.politicaNombre()),
                request.areasDisponibles() == null ? List.of() : request.areasDisponibles(),
                request.funcionariosDisponibles() == null ? List.of() : request.funcionariosDisponibles()
        );
        return post("/ia/generar-diagrama-actividades", payload, GenerarDiagramaActividadesIaResponse.class)
                .orElseGet(() -> generarDiagramaLocal(payload, "No se pudo conectar con el servicio de IA. Se usará una propuesta local."));
    }

    private List<PoliticaIaLite> cargarPoliticasComparables(List<PoliticaIaLite> desdeRequest) {
        if (desdeRequest != null && !desdeRequest.isEmpty()) {
            return desdeRequest.stream()
                    .filter(Objects::nonNull)
                    .toList();
        }
        return politicaRepository.findAll().stream()
                .filter(p -> p.getEstado() == EstadoPoliticaNegocio.GUARDADO)
                .map(this::toLite)
                .toList();
    }

    private PoliticaIaLite toLite(PoliticaNegocio politica) {
        return new PoliticaIaLite(politica.getId(), politica.getNombre(), politica.getDescripcion());
    }

    private <T> Optional<T> post(String path, Object body, Class<T> responseType) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(iaBaseUrl.replaceAll("/+$", "") + path))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(5))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(response.body(), responseType));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private SugerirPoliticaIaResponse sugerirPoliticaLocal(String texto, List<PoliticaIaLite> politicas, String mensaje) {
        if (politicas.isEmpty()) {
            return new SugerirPoliticaIaResponse(null, null, 0, "No existen políticas guardadas para comparar.", List.of(), "LOCAL", mensaje);
        }
        List<String> textoTokens = tokenize(texto);
        Map<String, Long> textoFreq = textoTokens.stream().collect(Collectors.groupingBy(x -> x, Collectors.counting()));
        List<PoliticaScore> scores = new ArrayList<>();
        for (PoliticaIaLite politica : politicas) {
            List<String> tokensPolitica = tokenize((politica.nombre() == null ? "" : politica.nombre()) + " " + (politica.descripcion() == null ? "" : politica.descripcion()));
            Set<String> inter = new LinkedHashSet<>(textoTokens);
            inter.retainAll(new LinkedHashSet<>(tokensPolitica));
            int score = 0;
            for (String token : inter) {
                score += Math.min(textoFreq.getOrDefault(token, 1L).intValue(), 2) + 1;
            }
            if (normalize(texto).contains(normalize(politica.nombre()))) {
                score += 4;
            }
            scores.add(new PoliticaScore(politica, score, new ArrayList<>(inter)));
        }
        scores.sort(Comparator.comparingInt(PoliticaScore::score).reversed());
        PoliticaScore mejor = scores.getFirst();
        int maxScore = Math.max(1, textoTokens.size() * 2);
        int confianza = Math.max(15, Math.min(98, (mejor.score() * 100) / maxScore));
        String motivo = mejor.coincidencias().isEmpty()
                ? "No hubo coincidencias fuertes; se eligió la política más cercana por nombre y descripción."
                : "La descripción coincide con: " + String.join(", ", mejor.coincidencias().stream().limit(5).toList()) + ".";
        List<AlternativaPoliticaIaResponse> alternativas = scores.stream().skip(1).limit(3)
                .filter(item -> item.score() > 0)
                .map(item -> new AlternativaPoliticaIaResponse(
                        item.politica().id(),
                        item.politica().nombre(),
                        Math.max(10, Math.min(95, (item.score() * 100) / maxScore))
                ))
                .toList();
        return new SugerirPoliticaIaResponse(
                mejor.politica().id(),
                mejor.politica().nombre(),
                confianza,
                motivo,
                alternativas,
                "LOCAL",
                mensaje
        );
    }

    private ExtraerDatosIaResponse extraerDatosLocal(String texto, String mensaje) {
        Map<String, String> datos = new LinkedHashMap<>();
        List<CampoDetectadoIaResponse> detectados = new ArrayList<>();
        detectarRegex(texto, "correo", Pattern.compile("[\\w.-]+@[\\w.-]+\\.\\w+"), 92, datos, detectados, false);
        detectarRegex(texto, "telefono", Pattern.compile("(?:(?:\\+?\\d{2,4}[\\s-]?)?(?:\\d[\\s-]?){7,12})"), 80, datos, detectados, false);
        detectarRegex(texto, "fecha", Pattern.compile("\\b\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}\\b"), 88, datos, detectados, false);
        detectarRegex(texto, "ci", Pattern.compile("(?:ci|c\\.i\\.|cedula|carnet)[^\\d]{0,10}(\\d{5,12})", Pattern.CASE_INSENSITIVE), 86, datos, detectados, true);
        detectarRegex(texto, "monto", Pattern.compile("(?:bs\\.?|bolivianos?|monto|total)[^\\d]{0,10}(\\d+(?:[\\.,]\\d{1,2})?)", Pattern.CASE_INSENSITIVE), 78, datos, detectados, true);

        Matcher nombreMatch = Pattern.compile("(?:mi nombre es|nombre[:\\s]+)([A-ZÁÉÍÓÚÑ][A-Za-zÁÉÍÓÚÑáéíóúñ]+(?:\\s+[A-ZÁÉÍÓÚÑ][A-Za-zÁÉÍÓÚÑáéíóúñ]+){1,3})").matcher(texto);
        if (nombreMatch.find()) {
            String valor = nombreMatch.group(1).trim();
            datos.put("nombre", valor);
            detectados.add(new CampoDetectadoIaResponse("nombre", valor, 84));
        }
        Matcher direccionMatch = Pattern.compile("(?:direccion|domicilio)[:\\s]+([^\\n,]{6,80})", Pattern.CASE_INSENSITIVE).matcher(texto);
        if (direccionMatch.find()) {
            String valor = direccionMatch.group(1).trim();
            datos.put("direccion", valor);
            detectados.add(new CampoDetectadoIaResponse("direccion", valor, 72));
        }
        if (!texto.isBlank()) {
            datos.putIfAbsent("observacionGeneral", texto.trim().length() > 240 ? texto.trim().substring(0, 240) : texto.trim());
        }
        String mensajeFinal = detectados.isEmpty() ? "No se encontraron datos suficientes." : "La IA generó sugerencias. Revise antes de guardar.";
        return new ExtraerDatosIaResponse(datos, quitarDuplicados(detectados), "LOCAL", mensaje != null ? mensaje : mensajeFinal);
    }

    private SugerirFormularioIaResponse sugerirFormularioLocal(String actividad, String descripcion, String mensaje) {
        String text = normalize(actividad + " " + (descripcion == null ? "" : descripcion));
        List<CampoFormularioSugeridoIaResponse> campos = new ArrayList<>();
        addCampo(campos, text.contains("revision") || text.contains("revisar") || text.contains("documental") || text.contains("documento"),
                new CampoFormularioSugeridoIaResponse("documentos_revisados", "Documentos revisados", TipoCampoFormulario.CHECKBOX, true, null, null, List.of("CI", "Solicitud", "Respaldo"), null, null, List.of(), List.of()));
        addCampo(campos, text.contains("revision") || text.contains("revisar") || text.contains("documental") || text.contains("documento"),
                new CampoFormularioSugeridoIaResponse("estado_revision", "Estado de revisión", TipoCampoFormulario.SELECT, true, null, null, List.of("Completo", "Observado", "Pendiente"), null, null, List.of(), List.of()));
        addCampo(campos, text.contains("revision") || text.contains("revisar") || text.contains("documental") || text.contains("documento"),
                new CampoFormularioSugeridoIaResponse("observacion", "Observación", TipoCampoFormulario.TEXTO_LARGO, false, "Detalle lo revisado", null, List.of(), null, null, List.of(), List.of()));
        addCampo(campos, text.contains("aprob") || text.contains("decision") || text.contains("valid"),
                new CampoFormularioSugeridoIaResponse("aprobado", "Aprobado", TipoCampoFormulario.RADIO, true, null, null, List.of("Sí", "No"), null, null, List.of(), List.of()));
        addCampo(campos, text.contains("aprob") || text.contains("decision") || text.contains("valid"),
                new CampoFormularioSugeridoIaResponse("motivo_decision", "Motivo de la decisión", TipoCampoFormulario.TEXTO_LARGO, false, null, null, List.of(), null, null, List.of(), List.of()));
        addCampo(campos, text.contains("pago") || text.contains("monto") || text.contains("cobro") || text.contains("finanza"),
                new CampoFormularioSugeridoIaResponse("monto", "Monto", TipoCampoFormulario.NUMERO, true, "Ej: 1500", null, List.of(), null, null, List.of(), List.of()));
        addCampo(campos, text.contains("pago") || text.contains("monto") || text.contains("cobro") || text.contains("finanza"),
                new CampoFormularioSugeridoIaResponse("fecha_pago", "Fecha de pago", TipoCampoFormulario.FECHA, true, null, null, List.of(), null, null, List.of(), List.of()));
        addCampo(campos, text.contains("pago") || text.contains("monto") || text.contains("cobro") || text.contains("finanza"),
                new CampoFormularioSugeridoIaResponse("comprobante", "Comprobante", TipoCampoFormulario.ARCHIVO, false, null, null, List.of(), false, ".pdf,.jpg,.png", List.of(), List.of()));
        if (text.contains("cliente") || text.contains("solicitante") || text.contains("usuario") || text.contains("persona")) {
            addCampo(campos, true, new CampoFormularioSugeridoIaResponse("nombre", "Nombre completo", TipoCampoFormulario.TEXTO, true, null, null, List.of(), null, null, List.of(), List.of()));
            addCampo(campos, true, new CampoFormularioSugeridoIaResponse("ci", "CI", TipoCampoFormulario.TEXTO, true, null, null, List.of(), null, null, List.of(), List.of()));
            addCampo(campos, true, new CampoFormularioSugeridoIaResponse("telefono", "Teléfono", TipoCampoFormulario.TELEFONO, false, null, null, List.of(), null, null, List.of(), List.of()));
            addCampo(campos, true, new CampoFormularioSugeridoIaResponse("correo", "Correo", TipoCampoFormulario.CORREO, false, null, null, List.of(), null, null, List.of(), List.of()));
        }
        addCampo(campos, text.contains("archivo") || text.contains("adjunto") || text.contains("evidencia"),
                new CampoFormularioSugeridoIaResponse("archivo_respaldo", "Archivo de respaldo", TipoCampoFormulario.ARCHIVO, false, null, null, List.of(), false, ".pdf,.doc,.docx,.jpg,.png", List.of(), List.of()));
        if (campos.isEmpty()) {
            campos.add(new CampoFormularioSugeridoIaResponse("resultado", "Resultado", TipoCampoFormulario.TEXTO_LARGO, true, "Registra el resultado de la actividad", null, List.of(), null, null, List.of(), List.of()));
            campos.add(new CampoFormularioSugeridoIaResponse("observacion", "Observación", TipoCampoFormulario.TEXTO_LARGO, false, null, null, List.of(), null, null, List.of(), List.of()));
        }
        return new SugerirFormularioIaResponse(campos, "LOCAL", mensaje != null ? mensaje : "Revise y ajuste los campos sugeridos antes de guardar.");
    }

    private GenerarDiagramaActividadesIaResponse generarDiagramaLocal(GenerarDiagramaActividadesIaRequest request, String mensaje) {
        String normalized = normalize(request.texto());
        boolean esCredito = normalized.contains("credito") || normalized.contains("prestamo") || normalized.contains("riesgo");

        List<DiagramaIaNodoResponse> nodos = new ArrayList<>();
        List<DiagramaIaConexionResponse> conexiones = new ArrayList<>();
        List<DiagramaIaFormularioSugeridoResponse> formularios = new ArrayList<>();
        List<String> recomendaciones = new ArrayList<>();

        nodos.add(new DiagramaIaNodoResponse("n0", TipoNodoFlujo.INICIO, "Inicio de solicitud", "Inicio del flujo propuesto.", null, null));
        nodos.add(new DiagramaIaNodoResponse("n1", TipoNodoFlujo.ACTIVIDAD, esCredito ? "Registrar solicitud del cliente" : "Registrar solicitud", "Captura inicial del caso.", firstOrNull(request.areasDisponibles()), firstOrNull(request.funcionariosDisponibles())));
        nodos.add(new DiagramaIaNodoResponse("n2", TipoNodoFlujo.ACTIVIDAD, "Revisar documentos", "Validación documental previa.", pickArea(request.areasDisponibles(), "document"), pickFuncionario(request.funcionariosDisponibles(), "revis")));
        nodos.add(new DiagramaIaNodoResponse("n3", TipoNodoFlujo.DECISION, "¿Documentos completos?", "Determina si la documentación es suficiente.", null, null));
        nodos.add(new DiagramaIaNodoResponse("n4", TipoNodoFlujo.ACTIVIDAD, "Solicitar corrección documental", "Pide subsanar la documentación.", pickArea(request.areasDisponibles(), "atenc"), pickFuncionario(request.funcionariosDisponibles(), "atenc")));
        nodos.add(new DiagramaIaNodoResponse("n5", TipoNodoFlujo.ACTIVIDAD, esCredito ? "Analizar riesgo crediticio" : "Analizar solicitud", "Evaluación principal del caso.", pickArea(request.areasDisponibles(), "riesgo"), pickFuncionario(request.funcionariosDisponibles(), "anal")));
        nodos.add(new DiagramaIaNodoResponse("n6", TipoNodoFlujo.DECISION, esCredito ? "¿Crédito aprobado?" : "¿Solicitud aprobada?", "Decisión principal.", null, null));
        nodos.add(new DiagramaIaNodoResponse("n7", TipoNodoFlujo.ACTIVIDAD, "Generar resolución", "Emisión del resultado formal.", pickArea(request.areasDisponibles(), "geren"), pickFuncionario(request.funcionariosDisponibles(), "geren")));
        nodos.add(new DiagramaIaNodoResponse("n8", TipoNodoFlujo.ACTIVIDAD, "Notificar resultado", "Comunicación al cliente.", pickArea(request.areasDisponibles(), "not"), pickFuncionario(request.funcionariosDisponibles(), "not")));
        nodos.add(new DiagramaIaNodoResponse("n9", TipoNodoFlujo.FIN, "Fin del trámite", "Cierre del flujo propuesto.", null, null));

        conexiones.add(new DiagramaIaConexionResponse("n0", "n1", TipoConexionFlujo.SECUENCIAL, null));
        conexiones.add(new DiagramaIaConexionResponse("n1", "n2", TipoConexionFlujo.SECUENCIAL, null));
        conexiones.add(new DiagramaIaConexionResponse("n2", "n3", TipoConexionFlujo.SECUENCIAL, null));
        conexiones.add(new DiagramaIaConexionResponse("n3", "n5", TipoConexionFlujo.CONDICIONAL, "Completo"));
        conexiones.add(new DiagramaIaConexionResponse("n3", "n4", TipoConexionFlujo.CONDICIONAL, "Incompleto"));
        conexiones.add(new DiagramaIaConexionResponse("n4", "n9", TipoConexionFlujo.SECUENCIAL, null));
        conexiones.add(new DiagramaIaConexionResponse("n5", "n6", TipoConexionFlujo.SECUENCIAL, null));
        conexiones.add(new DiagramaIaConexionResponse("n6", "n7", TipoConexionFlujo.CONDICIONAL, "Aprobado"));
        conexiones.add(new DiagramaIaConexionResponse("n6", "n8", TipoConexionFlujo.CONDICIONAL, "Rechazado"));
        conexiones.add(new DiagramaIaConexionResponse("n7", "n8", TipoConexionFlujo.SECUENCIAL, null));
        conexiones.add(new DiagramaIaConexionResponse("n8", "n9", TipoConexionFlujo.SECUENCIAL, null));

        for (DiagramaIaNodoResponse nodo : nodos) {
            if (nodo.tipo() != TipoNodoFlujo.ACTIVIDAD) {
                continue;
            }
            SugerirFormularioIaResponse sugerido = sugerirFormularioLocal(nodo.nombre(), nodo.descripcion(), null);
            formularios.add(new DiagramaIaFormularioSugeridoResponse(nodo.tempId(), nodo.nombre(), sugerido.camposSugeridos()));
        }

        recomendaciones.add("La IA genera una propuesta que debe ser revisada por el usuario antes de guardarse.");
        recomendaciones.add("Revise responsables, áreas y condiciones antes de aplicar el flujo.");
        recomendaciones.add("Si la política ya tiene nodos, use reemplazo solo después de confirmar manualmente.");

        return new GenerarDiagramaActividadesIaResponse(
                "Propuesta de flujo generada para " + (textoOpcional(request.politicaNombre()) != null ? request.politicaNombre() : "la descripción enviada") + ".",
                nodos,
                conexiones,
                formularios,
                recomendaciones,
                "LOCAL",
                mensaje
        );
    }

    private AnalizarDocumentoIaResponse analizarDocumentoLocal(String texto, String nombreArchivo, String mensaje) {
        ExtraerDatosIaResponse extraido = extraerDatosLocal(texto, null);
        String[] partes = texto.split("[\\n.!?]+");
        String resumen = Arrays.stream(partes).map(String::trim).filter(s -> !s.isBlank()).findFirst()
                .orElse("Documento sin suficiente contenido para resumir.");
        if (resumen.length() > 180) {
            resumen = resumen.substring(0, 180);
        }
        String recomendacion;
        if (extraido.datosExtraidos().containsKey("ci") || extraido.datosExtraidos().containsKey("nombre")) {
            recomendacion = "Validar los datos personales antes de continuar.";
        } else if (extraido.datosExtraidos().containsKey("monto")) {
            recomendacion = "Verificar el monto y su respaldo documental.";
        } else {
            recomendacion = "Revisar manualmente el contenido antes de validar el documento.";
        }
        return new AnalizarDocumentoIaResponse(resumen, extraido.datosExtraidos(), recomendacion, "LOCAL",
                mensaje != null ? mensaje : "Análisis básico completado para " + (nombreArchivo == null ? "el documento" : nombreArchivo) + ".");
    }

    private void detectarRegex(
            String texto,
            String nombre,
            Pattern pattern,
            int confianza,
            Map<String, String> datos,
            List<CampoDetectadoIaResponse> detectados,
            boolean useGroupOne
    ) {
        Matcher matcher = pattern.matcher(texto);
        if (!matcher.find()) {
            return;
        }
        String valor = useGroupOne && matcher.groupCount() >= 1 ? matcher.group(1) : matcher.group(0);
        if (valor == null) {
            return;
        }
        valor = valor.trim().replaceAll("^[\\s:.-]+|[\\s:.-]+$", "");
        if (valor.isBlank()) {
            return;
        }
        datos.put(nombre, valor);
        detectados.add(new CampoDetectadoIaResponse(nombre, valor, confianza));
    }

    private List<CampoDetectadoIaResponse> quitarDuplicados(List<CampoDetectadoIaResponse> detectados) {
        Set<String> seen = new HashSet<>();
        List<CampoDetectadoIaResponse> result = new ArrayList<>();
        for (CampoDetectadoIaResponse item : detectados) {
            String key = item.nombre() + "|" + item.valor();
            if (seen.add(key)) {
                result.add(item);
            }
        }
        return result;
    }

    private void addCampo(List<CampoFormularioSugeridoIaResponse> campos, boolean condicion, CampoFormularioSugeridoIaResponse campo) {
        if (!condicion) {
            return;
        }
        boolean exists = campos.stream().anyMatch(item -> item.key().equals(campo.key()));
        if (!exists) {
            campos.add(campo);
        }
    }

    private String textoObligatorio(String valor, String mensaje) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new BadRequestException(mensaje);
        }
        return valor.trim();
    }

    private String textoOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String t = valor.trim();
        return t.isEmpty() ? null : t;
    }

    private String normalize(String value) {
        String normalized = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD);
        normalized = normalized.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        return normalized.replaceAll("\\s+", " ").trim();
    }

    private String firstOrNull(List<String> values) {
        return values == null || values.isEmpty() ? null : values.getFirst();
    }

    private String pickArea(List<String> areas, String hint) {
        if (areas == null || areas.isEmpty()) {
            return null;
        }
        String normalizedHint = normalize(hint);
        return areas.stream()
                .filter(Objects::nonNull)
                .filter(area -> normalize(area).contains(normalizedHint))
                .findFirst()
                .orElse(areas.getFirst());
    }

    private String pickFuncionario(List<String> funcionarios, String hint) {
        if (funcionarios == null || funcionarios.isEmpty()) {
            return null;
        }
        String normalizedHint = normalize(hint);
        return funcionarios.stream()
                .filter(Objects::nonNull)
                .filter(nombre -> normalize(nombre).contains(normalizedHint))
                .findFirst()
                .orElse(funcionarios.getFirst());
    }

    private List<String> tokenize(String value) {
        String normalized = normalize(value);
        Set<String> stopwords = Set.of("de", "la", "el", "los", "las", "y", "o", "en", "para", "por", "con", "un", "una", "del", "al", "que", "se", "su", "sus", "mi", "me", "necesita", "solicita", "solicito", "quiero", "proceso", "tramite", "cliente");
        return Arrays.stream(normalized.split("[^a-z0-9]+"))
                .map(String::trim)
                .filter(token -> !token.isBlank())
                .filter(token -> token.length() > 1)
                .filter(token -> !stopwords.contains(token))
                .toList();
    }

    private record PoliticaScore(PoliticaIaLite politica, int score, List<String> coincidencias) {
    }
}
