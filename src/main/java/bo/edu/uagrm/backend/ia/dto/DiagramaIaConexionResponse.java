package bo.edu.uagrm.backend.ia.dto;

import bo.edu.uagrm.backend.workflow.model.TipoConexionFlujo;

public record DiagramaIaConexionResponse(
        String fromTempId,
        String toTempId,
        TipoConexionFlujo tipo,
        String condicionEtiqueta
) {
}
