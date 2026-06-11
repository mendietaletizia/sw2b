package bo.edu.uagrm.backend.documental.dto;

import java.time.Instant;

public record VersionDocumentoResponse(
        String id,
        String documentoId,
        int numeroVersion,
        String nombreGuardado,
        String rutaArchivo,
        String cargadoPorId,
        String cargadoPorNombre,
        Instant fechaVersion,
        String observacion,
        long tamanio,
        String tipoArchivo
) {
}
