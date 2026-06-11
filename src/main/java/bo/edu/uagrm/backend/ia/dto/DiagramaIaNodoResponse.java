package bo.edu.uagrm.backend.ia.dto;

import bo.edu.uagrm.backend.workflow.model.TipoNodoFlujo;

public record DiagramaIaNodoResponse(
        String tempId,
        TipoNodoFlujo tipo,
        String nombre,
        String descripcion,
        String areaSugerida,
        String responsableSugerido
) {
}
