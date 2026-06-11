package bo.edu.uagrm.backend.documental.storage;

public record StoredFileInfo(
        String nombreGuardado,
        String rutaArchivo,
        StorageProviderType proveedorStorage,
        String urlArchivo
) {
}
