package bo.edu.uagrm.backend.documental.dto;

public record ValidarDocumentoRequest(
        String usuarioId,
        String estado,
        String observacion
) {
}
