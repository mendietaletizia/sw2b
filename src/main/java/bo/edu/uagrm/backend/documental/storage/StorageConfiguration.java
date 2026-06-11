package bo.edu.uagrm.backend.documental.storage;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfiguration {

    @Bean
    public LocalArchivoStorageService localArchivoStorageService(StorageProperties properties) {
        return new LocalArchivoStorageService(properties);
    }

    @Bean
    public S3ArchivoStorageService s3ArchivoStorageService(StorageProperties properties) {
        return new S3ArchivoStorageService(properties);
    }

    @Bean
    public ArchivoStorageService archivoStorageService(
            StorageProperties properties,
            LocalArchivoStorageService localArchivoStorageService,
            S3ArchivoStorageService s3ArchivoStorageService
    ) {
        return properties.providerType() == StorageProviderType.S3
                ? s3ArchivoStorageService
                : localArchivoStorageService;
    }
}
