package bo.edu.uagrm.backend.reportes.dto;

public record ReporteResumenResponse(
        int totalTramites,
        int totalFinalizados,
        int totalEnProceso,
        int totalObservados,
        int totalCancelados,
        long totalDocumentos,
        int totalClientesUnicos
) {
}
