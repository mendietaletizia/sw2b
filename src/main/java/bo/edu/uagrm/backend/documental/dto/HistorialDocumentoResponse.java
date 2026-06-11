package bo.edu.uagrm.backend.documental.dto;

import java.time.Instant;

public record HistorialDocumentoResponse(
        String id,
        String documentoId,
        String tramiteId,
        String usuarioId,
        String accion,
        String descripcion,
        Instant fecha
) {
}
