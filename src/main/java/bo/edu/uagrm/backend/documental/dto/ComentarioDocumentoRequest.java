package bo.edu.uagrm.backend.documental.dto;

public record ComentarioDocumentoRequest(
        String usuarioId,
        String comentario
) {
}
