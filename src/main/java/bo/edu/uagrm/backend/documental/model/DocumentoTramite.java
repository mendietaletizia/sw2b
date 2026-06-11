package bo.edu.uagrm.backend.documental.model;

import bo.edu.uagrm.backend.documental.storage.StorageProviderType;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "documentos_tramite")
public class DocumentoTramite {

    @Id
    private String id;

    @Indexed
    private String tramiteId;

    @Indexed
    private String politicaId;

    private String nombreOriginal;
    private String nombreGuardado;
    private String tipoArchivo;
    private String extension;
    private long tamanio;
    private String rutaArchivo;
    private StorageProviderType proveedorStorage;
    private String urlArchivo;
    private int versionActual;
    private String cargadoPorId;
    private String cargadoPorNombre;
    private Instant fechaCarga;
    private EstadoDocumento estado;
    private String observacion;

    public DocumentoTramite() {
    }

    public DocumentoTramite(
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
            String cargadoPorId,
            String cargadoPorNombre,
            String observacion
    ) {
        this.tramiteId = tramiteId;
        this.politicaId = politicaId;
        this.nombreOriginal = nombreOriginal;
        this.nombreGuardado = nombreGuardado;
        this.tipoArchivo = tipoArchivo;
        this.extension = extension;
        this.tamanio = tamanio;
        this.rutaArchivo = rutaArchivo;
        this.proveedorStorage = proveedorStorage;
        this.urlArchivo = urlArchivo;
        this.versionActual = 1;
        this.cargadoPorId = cargadoPorId;
        this.cargadoPorNombre = cargadoPorNombre;
        this.fechaCarga = Instant.now();
        this.estado = EstadoDocumento.ACTIVO;
        this.observacion = observacion;
    }

    public String getId() { return id; }
    public String getTramiteId() { return tramiteId; }
    public String getPoliticaId() { return politicaId; }
    public String getNombreOriginal() { return nombreOriginal; }
    public String getNombreGuardado() { return nombreGuardado; }
    public String getTipoArchivo() { return tipoArchivo; }
    public String getExtension() { return extension; }
    public long getTamanio() { return tamanio; }
    public String getRutaArchivo() { return rutaArchivo; }
    public StorageProviderType getProveedorStorage() { return proveedorStorage; }
    public String getUrlArchivo() { return urlArchivo; }
    public int getVersionActual() { return versionActual; }
    public String getCargadoPorId() { return cargadoPorId; }
    public String getCargadoPorNombre() { return cargadoPorNombre; }
    public Instant getFechaCarga() { return fechaCarga; }
    public EstadoDocumento getEstado() { return estado; }
    public String getObservacion() { return observacion; }

    public void setId(String id) { this.id = id; }
    public void setVersionActual(int versionActual) { this.versionActual = versionActual; }
    public void setNombreOriginal(String nombreOriginal) { this.nombreOriginal = nombreOriginal; }
    public void setNombreGuardado(String nombreGuardado) { this.nombreGuardado = nombreGuardado; }
    public void setTipoArchivo(String tipoArchivo) { this.tipoArchivo = tipoArchivo; }
    public void setExtension(String extension) { this.extension = extension; }
    public void setTamanio(long tamanio) { this.tamanio = tamanio; }
    public void setRutaArchivo(String rutaArchivo) { this.rutaArchivo = rutaArchivo; }
    public void setProveedorStorage(StorageProviderType proveedorStorage) { this.proveedorStorage = proveedorStorage; }
    public void setUrlArchivo(String urlArchivo) { this.urlArchivo = urlArchivo; }
    public void setEstado(EstadoDocumento estado) { this.estado = estado; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
}
