package bo.edu.uagrm.backend.documental.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class StorageProperties {

    @Value("${storage.provider:local}")
    private String provider;

    @Value("${storage.local.base-path:uploads}")
    private String localBasePath;

    @Value("${aws.region:us-east-1}")
    private String awsRegion;

    @Value("${aws.s3.bucket:}")
    private String s3Bucket;

    @Value("${aws.s3.prefix:workflow-documentos}")
    private String s3Prefix;

    public StorageProviderType providerType() {
        return StorageProviderType.from(provider);
    }

    public String getProvider() {
        return provider;
    }

    public String getLocalBasePath() {
        return localBasePath;
    }

    public String getAwsRegion() {
        return awsRegion;
    }

    public String getS3Bucket() {
        return s3Bucket;
    }

    public String getS3Prefix() {
        return s3Prefix;
    }

    public boolean isS3Configured() {
        return getS3Bucket() != null && !getS3Bucket().isBlank() && getAwsRegion() != null && !getAwsRegion().isBlank();
    }
}
