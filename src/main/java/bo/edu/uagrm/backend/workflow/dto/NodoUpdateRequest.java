package bo.edu.uagrm.backend.workflow.dto;

import bo.edu.uagrm.backend.workflow.model.TipoNodoFlujo;

public record NodoUpdateRequest(
        TipoNodoFlujo tipo,
        String nombre,
        String descripcion,
        String responsableUsuarioId,
        Double posX,
        Double posY,
        String laneId,
        String areaId
) {
}

