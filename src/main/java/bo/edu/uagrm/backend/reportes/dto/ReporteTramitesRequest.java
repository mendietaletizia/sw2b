package bo.edu.uagrm.backend.reportes.dto;

public record ReporteTramitesRequest(
        String fechaInicio,
        String fechaFin,
        String politicaId,
        String estado,
        String areaId,
        String funcionarioId,
        String clienteId,
        String textoLibre
) {
}
