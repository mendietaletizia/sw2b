package bo.edu.uagrm.backend.documental.dto;

public record StorageStatusResponse(
        String provider,
        boolean s3Configurado,
        String bucket,
        String mensaje
) {
}
