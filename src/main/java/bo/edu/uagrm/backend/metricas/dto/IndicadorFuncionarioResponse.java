package bo.edu.uagrm.backend.metricas.dto;

public record IndicadorFuncionarioResponse(
        String funcionarioId,
        String funcionario,
        String area,
        long tareasPendientes,
        long tareasCompletadas,
        double tiempoPromedioAtencionHoras,
        String cargaTrabajo,
        String riesgo
) {
}
