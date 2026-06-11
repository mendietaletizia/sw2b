package bo.edu.uagrm.backend.documental.storage;

public enum StorageProviderType {
    LOCAL,
    S3;

    public static StorageProviderType from(String value) {
        if (value == null || value.isBlank()) {
            return LOCAL;
        }
        try {
            return StorageProviderType.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            return LOCAL;
        }
    }
}
