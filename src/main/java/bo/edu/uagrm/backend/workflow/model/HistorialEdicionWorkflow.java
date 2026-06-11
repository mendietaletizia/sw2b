package bo.edu.uagrm.backend.workflow.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "historial_edicion_workflow")
public class HistorialEdicionWorkflow {

    @Id
    private String id;

    @Indexed
    private String politicaId;

    @Indexed
    private String usuarioId;

    private String accion;
    private String descripcion;
    private Instant fecha;

    public HistorialEdicionWorkflow() {
    }

    public HistorialEdicionWorkflow(String politicaId, String usuarioId, String accion, String descripcion) {
        this.politicaId = politicaId;
        this.usuarioId = usuarioId;
        this.accion = accion;
        this.descripcion = descripcion;
        this.fecha = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getPoliticaId() {
        return politicaId;
    }

    public String getUsuarioId() {
        return usuarioId;
    }

    public String getAccion() {
        return accion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Instant getFecha() {
        return fecha;
    }
}
