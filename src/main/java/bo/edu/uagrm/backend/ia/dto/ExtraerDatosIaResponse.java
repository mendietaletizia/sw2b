package bo.edu.uagrm.backend.ia.dto;

import java.util.List;
import java.util.Map;

public record ExtraerDatosIaResponse(
        Map<String, String> datosExtraidos,
        List<CampoDetectadoIaResponse> camposDetectados,
        String motor,
        String mensaje
) {
}
