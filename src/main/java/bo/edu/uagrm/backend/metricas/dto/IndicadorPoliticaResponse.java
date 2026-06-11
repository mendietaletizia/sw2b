package bo.edu.uagrm.backend.metricas.dto;

public record IndicadorPoliticaResponse(
        String politicaId,
        String politica,
        long tramitesIniciados,
        long tramitesFinalizados,
        long tramitesEnProceso,
        double tiempoPromedioAtencionHoras,
        long documentosAsociados,
        double porcentajeFinalizacion
) {
}
