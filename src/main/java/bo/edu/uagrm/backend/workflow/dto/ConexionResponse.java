package bo.edu.uagrm.backend.workflow.dto;

import bo.edu.uagrm.backend.workflow.model.TipoConexionFlujo;

import java.time.Instant;

public record ConexionResponse(
        String id,
        String politicaId,
        String desdeNodoId,
        String hastaNodoId,
        TipoConexionFlujo tipo,
        String condicionEtiqueta,
        Instant createdAt
) {
}

