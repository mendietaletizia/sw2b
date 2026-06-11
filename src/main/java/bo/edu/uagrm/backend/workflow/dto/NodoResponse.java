package bo.edu.uagrm.backend.workflow.dto;

import bo.edu.uagrm.backend.workflow.model.TipoNodoFlujo;

import java.time.Instant;

public record NodoResponse(
        String id,
        String politicaId,
        TipoNodoFlujo tipo,
        String nombre,
        String descripcion,
        String responsableUsuarioId,
        Double posX,
        Double posY,
        String laneId,
        String areaId,
        Instant createdAt
) {
}

