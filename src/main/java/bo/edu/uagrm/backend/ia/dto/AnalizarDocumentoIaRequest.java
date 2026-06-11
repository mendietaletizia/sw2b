package bo.edu.uagrm.backend.ia.dto;

public record AnalizarDocumentoIaRequest(
        String documentoId,
        String usuarioId,
        String nombreArchivo,
        String texto
) {
}
