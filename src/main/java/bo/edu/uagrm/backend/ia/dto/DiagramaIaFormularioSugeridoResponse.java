package bo.edu.uagrm.backend.ia.dto;

import java.util.List;

public record DiagramaIaFormularioSugeridoResponse(
        String actividadTempId,
        String actividadNombre,
        List<CampoFormularioSugeridoIaResponse> campos
) {
}
