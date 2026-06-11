package bo.edu.uagrm.backend.metricas.dto;

public record IndicadorAreaResponse(
        String areaId,
        String area,
        long tareasPendientes,
        long tareasCompletadas,
        long tramitesEnProceso,
        double tiempoPromedioAtencionHoras,
        String riesgo
) {
}
