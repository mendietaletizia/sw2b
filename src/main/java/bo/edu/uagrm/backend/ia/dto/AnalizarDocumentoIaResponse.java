package bo.edu.uagrm.backend.ia.dto;

import java.util.Map;

public record AnalizarDocumentoIaResponse(
        String resumen,
        Map<String, String> datosDetectados,
        String recomendacion,
        String motor,
        String mensaje
) {
}
