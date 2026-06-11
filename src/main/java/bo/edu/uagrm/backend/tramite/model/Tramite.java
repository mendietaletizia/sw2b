package bo.edu.uagrm.backend.tramite.model;

import jakarta.validation.constraints.NotBlank;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "tramites")
public class Tramite {

    @Id
    private String id;

    @NotBlank(message = "politicaId es obligatorio")
    @Indexed
    private String politicaId;

    @NotBlank(message = "clienteId es obligatorio")
    @Indexed
    private String clienteId;

    private EstadoTramite estadoActual;

    @Indexed
    private String areaActualId;

    @Indexed
    private String nodoActualId;

    private Instant fechaCreacion;

    private String observacionGeneral;

    private List<AdjuntoTramite> adjuntos = new ArrayList<>();

    public Tramite() {
    }

    public Tramite(String politicaId, String clienteId, String observacionGeneral) {
        this.politicaId = politicaId;
        this.clienteId = clienteId;
        this.observacionGeneral = observacionGeneral;
        this.estadoActual = EstadoTramite.INICIADO;
        this.fechaCreacion = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getPoliticaId() {
        return politicaId;
    }

    public String getClienteId() {
        return clienteId;
    }

    public EstadoTramite getEstadoActual() {
        return estadoActual;
    }

    public void setEstadoActual(EstadoTramite estadoActual) {
        this.estadoActual = estadoActual;
    }

    public String getAreaActualId() {
        return areaActualId;
    }

    public void setAreaActualId(String areaActualId) {
        this.areaActualId = areaActualId;
    }

    public String getNodoActualId() {
        return nodoActualId;
    }

    public void setNodoActualId(String nodoActualId) {
        this.nodoActualId = nodoActualId;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public String getObservacionGeneral() {
        return observacionGeneral;
    }

    public void setObservacionGeneral(String observacionGeneral) {
        this.observacionGeneral = observacionGeneral;
    }

    public List<AdjuntoTramite> getAdjuntos() {
        return adjuntos;
    }

    public void setAdjuntos(List<AdjuntoTramite> adjuntos) {
        this.adjuntos = adjuntos == null ? new ArrayList<>() : adjuntos;
    }

    public void agregarAdjunto(AdjuntoTramite adjunto) {
        this.adjuntos.add(adjunto);
    }
}

