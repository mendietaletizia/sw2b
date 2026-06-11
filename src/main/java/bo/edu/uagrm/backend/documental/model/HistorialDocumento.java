package bo.edu.uagrm.backend.documental.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "historial_documento")
public class HistorialDocumento {
    @Id
    private String id;

    @Indexed
    private String documentoId;

    private String tramiteId;
    private String usuarioId;
    private String accion;
    private String descripcion;
    private Instant fecha;

    public HistorialDocumento() {
    }

    public HistorialDocumento(String documentoId, String tramiteId, String usuarioId, String accion, String descripcion) {
        this.documentoId = documentoId;
        this.tramiteId = tramiteId;
        this.usuarioId = usuarioId;
        this.accion = accion;
        this.descripcion = descripcion;
        this.fecha = Instant.now();
    }

    public String getId() { return id; }
    public String getDocumentoId() { return documentoId; }
    public String getTramiteId() { return tramiteId; }
    public String getUsuarioId() { return usuarioId; }
    public String getAccion() { return accion; }
    public String getDescripcion() { return descripcion; }
    public Instant getFecha() { return fecha; }
}
