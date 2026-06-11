package bo.edu.uagrm.backend.documental.dto;

import java.time.Instant;

public record ComentarioDocumentoResponse(
        String id,
        String documentoId,
        String usuarioId,
        String usuarioNombre,
        String comentario,
        Instant fechaComentario
) {
}
