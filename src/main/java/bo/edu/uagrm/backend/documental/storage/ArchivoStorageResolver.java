package bo.edu.uagrm.backend.documental.storage;

import org.springframework.stereotype.Service;

@Service
public class ArchivoStorageResolver {

    private final StorageProperties properties;
    private final LocalArchivoStorageService localArchivoStorageService;
    private final S3ArchivoStorageService s3ArchivoStorageService;

    public ArchivoStorageResolver(
            StorageProperties properties,
            LocalArchivoStorageService localArchivoStorageService,
            S3ArchivoStorageService s3ArchivoStorageService
    ) {
        this.properties = properties;
        this.localArchivoStorageService = localArchivoStorageService;
        this.s3ArchivoStorageService = s3ArchivoStorageService;
    }

    public ArchivoStorageService storageConfigurado() {
        return storageFor(properties.providerType());
    }

    public ArchivoStorageService storageFor(StorageProviderType provider) {
        return provider == StorageProviderType.S3
                ? s3ArchivoStorageService
                : localArchivoStorageService;
    }
}
