package bo.edu.uagrm.backend.documental.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "versiones_documento")
public class VersionDocumento {
    @Id
    private String id;

    @Indexed
    private String documentoId;

    private int numeroVersion;
    private String nombreGuardado;
    private String rutaArchivo;
    private String cargadoPorId;
    private String cargadoPorNombre;
    private Instant fechaVersion;
    private String observacion;
    private long tamanio;
    private String tipoArchivo;

    public VersionDocumento() {
    }

    public VersionDocumento(String documentoId, int numeroVersion, String nombreGuardado, String rutaArchivo,
                            String cargadoPorId, String cargadoPorNombre, String observacion, long tamanio, String tipoArchivo) {
        this.documentoId = documentoId;
        this.numeroVersion = numeroVersion;
        this.nombreGuardado = nombreGuardado;
        this.rutaArchivo = rutaArchivo;
        this.cargadoPorId = cargadoPorId;
        this.cargadoPorNombre = cargadoPorNombre;
        this.fechaVersion = Instant.now();
        this.observacion = observacion;
        this.tamanio = tamanio;
        this.tipoArchivo = tipoArchivo;
    }

    public String getId() { return id; }
    public String getDocumentoId() { return documentoId; }
    public int getNumeroVersion() { return numeroVersion; }
    public String getNombreGuardado() { return nombreGuardado; }
    public String getRutaArchivo() { return rutaArchivo; }
    public String getCargadoPorId() { return cargadoPorId; }
    public String getCargadoPorNombre() { return cargadoPorNombre; }
    public Instant getFechaVersion() { return fechaVersion; }
    public String getObservacion() { return observacion; }
    public long getTamanio() { return tamanio; }
    public String getTipoArchivo() { return tipoArchivo; }
}
