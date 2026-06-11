package bo.edu.uagrm.backend.ia.dto;

import java.util.List;

public record SugerirFormularioIaResponse(
        List<CampoFormularioSugeridoIaResponse> camposSugeridos,
        String motor,
        String mensaje
) {
}
