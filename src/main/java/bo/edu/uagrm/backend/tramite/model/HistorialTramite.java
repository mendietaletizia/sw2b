package bo.edu.uagrm.backend.tramite.model;

import jakarta.validation.constraints.NotBlank;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "historial_tramite")
public class HistorialTramite {

    @Id
    private String id;

    @NotBlank(message = "tramiteId es obligatorio")
    @Indexed
    private String tramiteId;

    private Instant fecha;

    @NotBlank(message = "accion es obligatoria")
    private String accion;

    private String usuarioId;

    private String areaId;

    private String detalle;

    public HistorialTramite() {
    }

    public HistorialTramite(String tramiteId, String accion, String usuarioId, String areaId, String detalle) {
        this.tramiteId = tramiteId;
        this.accion = accion;
        this.usuarioId = usuarioId;
        this.areaId = areaId;
        this.detalle = detalle;
        this.fecha = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTramiteId() {
        return tramiteId;
    }

    public Instant getFecha() {
        return fecha;
    }

    public String getAccion() {
        return accion;
    }

    public String getUsuarioId() {
        return usuarioId;
    }

    public String getAreaId() {
        return areaId;
    }

    public String getDetalle() {
        return detalle;
    }
}

