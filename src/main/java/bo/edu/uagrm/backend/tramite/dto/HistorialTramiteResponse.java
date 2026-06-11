package bo.edu.uagrm.backend.tramite.dto;

import java.time.Instant;

public record HistorialTramiteResponse(
        String id,
        String tramiteId,
        Instant fecha,
        String accion,
        String usuarioId,
        String areaId,
        String detalle
) {
}

