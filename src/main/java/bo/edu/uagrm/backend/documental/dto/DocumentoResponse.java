package bo.edu.uagrm.backend.documental.dto;

import bo.edu.uagrm.backend.documental.model.EstadoDocumento;
import bo.edu.uagrm.backend.documental.storage.StorageProviderType;
import java.time.Instant;

public record DocumentoResponse(
        String id,
        String tramiteId,
        String politicaId,
        String nombreOriginal,
        String nombreGuardado,
        String tipoArchivo,
        String extension,
        long tamanio,
        String rutaArchivo,
        StorageProviderType proveedorStorage,
        String urlArchivo,
        int versionActual,
        String cargadoPorId,
        String cargadoPorNombre,
        Instant fechaCarga,
        EstadoDocumento estado,
        String observacion
) {
}
