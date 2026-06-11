package bo.edu.uagrm.backend.metricas.dto;

public record DashboardMetricasResponse(
        long totalTramites,
        long tramitesIniciados,
        long tramitesEnProceso,
        long tramitesObservados,
        long tramitesFinalizados,
        long tramitesCancelados,
        long tareasPendientes,
        long tareasCompletadas,
        long documentosCargados,
        long politicasGuardadas,
        double tiempoPromedioAtencionHoras,
        long cuellosBotellaDetectados
) {
}
