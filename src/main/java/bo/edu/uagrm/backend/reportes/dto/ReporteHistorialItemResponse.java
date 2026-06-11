package bo.edu.uagrm.backend.reportes.dto;

import java.time.Instant;

public record ReporteHistorialItemResponse(
        Instant fecha,
        String accion,
        String usuario,
        String area,
        String detalle
) {
}
