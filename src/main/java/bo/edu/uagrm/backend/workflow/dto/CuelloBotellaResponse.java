package bo.edu.uagrm.backend.workflow.dto;

import java.util.List;

public record CuelloBotellaResponse(
        String politicaId,
        String politicaNombre,
        String resumenTexto,
        boolean iaDisponible,
        CuelloBotellaResumenResponse resumen,
        List<CuelloBotellaAnalisisItem> resultados
) {
}
