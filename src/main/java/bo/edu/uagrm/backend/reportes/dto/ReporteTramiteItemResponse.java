package bo.edu.uagrm.backend.reportes.dto;

import java.time.Instant;
import java.util.List;

public record ReporteTramiteItemResponse(
        String tramiteId,
        String codigo,
        String cliente,
        String politica,
        String estado,
        String areaActual,
        String funcionarioActual,
        Instant fechaInicio,
        Instant fechaFinalizacion,
        long cantidadDocumentos,
        String observacionResumen,
        Instant ultimaActualizacion,
        String ultimaAccion,
        String ultimaArea,
        String ultimoUsuario,
        List<ReporteHistorialItemResponse> historial
) {
}
