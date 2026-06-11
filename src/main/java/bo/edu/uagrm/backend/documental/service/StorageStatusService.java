package bo.edu.uagrm.backend.documental.service;

import bo.edu.uagrm.backend.documental.dto.StorageStatusResponse;
import bo.edu.uagrm.backend.documental.storage.StorageProperties;
import bo.edu.uagrm.backend.documental.storage.StorageProviderType;
import org.springframework.stereotype.Service;

@Service
public class StorageStatusService {

    private final StorageProperties properties;

    public StorageStatusService(StorageProperties properties) {
        this.properties = properties;
    }

    public StorageStatusResponse getStatus() {
        StorageProviderType provider = properties.providerType();
        boolean s3Configurado = properties.isS3Configured();
        if (provider == StorageProviderType.S3) {
            if (s3Configurado) {
                return new StorageStatusResponse(
                        "S3",
                        true,
                        properties.getS3Bucket(),
                        "El sistema está usando AWS S3 para documentos."
                );
            }
            return new StorageStatusResponse(
                    "S3",
                    false,
                    properties.getS3Bucket() == null || properties.getS3Bucket().isBlank() ? null : properties.getS3Bucket(),
                    "AWS S3 no está configurado correctamente. Complete bucket y región, o cambie a almacenamiento local."
            );
        }
        return new StorageStatusResponse(
                "LOCAL",
                s3Configurado,
                s3Configurado ? properties.getS3Bucket() : null,
                "El sistema está usando almacenamiento local."
        );
    }
}
