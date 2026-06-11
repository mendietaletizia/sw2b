package bo.edu.uagrm.backend.tramite.model;

import java.time.Instant;

public class AdjuntoTramite {
    private String id;
    private String originalName;
    private String contentType;
    private long size;
    private String storagePath;
    private Instant uploadedAt;

    public AdjuntoTramite() {
    }

    public AdjuntoTramite(String id, String originalName, String contentType, long size, String storagePath) {
        this.id = id;
        this.originalName = originalName;
        this.contentType = contentType;
        this.size = size;
        this.storagePath = storagePath;
        this.uploadedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}

