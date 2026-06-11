package bo.edu.uagrm.backend.workflow.dto;

public record CuelloBotellaResumenResponse(
        int totalActividades,
        int cuellosDetectados,
        int riesgosAltos,
        int riesgosMedios
) {
}
