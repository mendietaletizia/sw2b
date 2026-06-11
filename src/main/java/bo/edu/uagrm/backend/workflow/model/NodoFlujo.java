package bo.edu.uagrm.backend.workflow.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "nodos_flujo")
public class NodoFlujo {

    @Id
    private String id;

    @NotBlank(message = "El politicaId es obligatorio")
    private String politicaId;

    @NotNull(message = "El tipo es obligatorio")
    private TipoNodoFlujo tipo;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    private String descripcion;

    private String responsableUsuarioId;

    private Double posX;
    private Double posY;

    /** Carril (swimlane) donde se colocó el nodo en el editor visual. */
    private String laneId;

    /** Área organizacional opcional asociada al nodo (p. ej. alineada al carril). */
    private String areaId;

    private Instant createdAt;

    public NodoFlujo() {
    }

    public NodoFlujo(String politicaId, TipoNodoFlujo tipo, String nombre, String descripcion, String responsableUsuarioId) {
        this.politicaId = politicaId;
        this.tipo = tipo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.responsableUsuarioId = responsableUsuarioId;
        this.posX = null;
        this.posY = null;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getPoliticaId() {
        return politicaId;
    }

    public void setPoliticaId(String politicaId) {
        this.politicaId = politicaId;
    }

    public TipoNodoFlujo getTipo() {
        return tipo;
    }

    public void setTipo(TipoNodoFlujo tipo) {
        this.tipo = tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getResponsableUsuarioId() {
        return responsableUsuarioId;
    }

    public void setResponsableUsuarioId(String responsableUsuarioId) {
        this.responsableUsuarioId = responsableUsuarioId;
    }

    public Double getPosX() {
        return posX;
    }

    public void setPosX(Double posX) {
        this.posX = posX;
    }

    public Double getPosY() {
        return posY;
    }

    public void setPosY(Double posY) {
        this.posY = posY;
    }

    public String getLaneId() {
        return laneId;
    }

    public void setLaneId(String laneId) {
        this.laneId = laneId;
    }

    public String getAreaId() {
        return areaId;
    }

    public void setAreaId(String areaId) {
        this.areaId = areaId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

