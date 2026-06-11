package bo.edu.uagrm.backend.workflow.dto;

import java.util.List;

public record CuelloBotellaAnalisisRequest(
        String politicaId,
        List<CuelloBotellaActividadData> actividades
) {
}
