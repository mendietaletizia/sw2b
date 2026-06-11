package bo.edu.uagrm.backend.reportes.dto;

import java.util.List;

public record ReporteTramitesResponse(
        int total,
        ReporteResumenResponse resumen,
        List<ReporteTramiteItemResponse> resultados
) {
}
