package bo.edu.uagrm.backend.workflow.model;

import jakarta.validation.constraints.NotBlank;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "politicas_negocio")
public class PoliticaNegocio {

    @Id
    private String id;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    private String descripcion;

    private EstadoPoliticaNegocio estado;

    @NotBlank(message = "El creadorUsuarioId es obligatorio")
    private String creadorUsuarioId;

    private List<String> colaboradoresUsuarioIds = new ArrayList<>();

    /** Carriles del diagrama de actividades (orden visual). */
    private List<SwimlaneDef> swimlanes = new ArrayList<>();

    private Instant createdAt;
    private Instant updatedAt;

    /** CU11 — Momento del último cambio de {@link #estado} distinto al anterior (null en documentos antiguos). */
    private Instant estadoCambiadoEn;

    /** CU11 — Usuario que aplicó el último cambio de {@link #estado}. */
    private String estadoCambiadoPorUsuarioId;

    private Long versionWorkflow;

    public PoliticaNegocio() {
    }

    public PoliticaNegocio(String nombre, String descripcion, String creadorUsuarioId) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.creadorUsuarioId = creadorUsuarioId;
        this.estado = EstadoPoliticaNegocio.EDICION;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
        this.versionWorkflow = 1L;
    }

    public String getId() {
        return id;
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

    public EstadoPoliticaNegocio getEstado() {
        return estado;
    }

    public void setEstado(EstadoPoliticaNegocio estado) {
        this.estado = estado;
    }

    public String getCreadorUsuarioId() {
        return creadorUsuarioId;
    }

    public void setCreadorUsuarioId(String creadorUsuarioId) {
        this.creadorUsuarioId = creadorUsuarioId;
    }

    public List<String> getColaboradoresUsuarioIds() {
        return colaboradoresUsuarioIds;
    }

    public void setColaboradoresUsuarioIds(List<String> colaboradoresUsuarioIds) {
        this.colaboradoresUsuarioIds = colaboradoresUsuarioIds == null ? new ArrayList<>() : colaboradoresUsuarioIds;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public Instant getEstadoCambiadoEn() {
        return estadoCambiadoEn;
    }

    public void setEstadoCambiadoEn(Instant estadoCambiadoEn) {
        this.estadoCambiadoEn = estadoCambiadoEn;
    }

    public String getEstadoCambiadoPorUsuarioId() {
        return estadoCambiadoPorUsuarioId;
    }

    public void setEstadoCambiadoPorUsuarioId(String estadoCambiadoPorUsuarioId) {
        this.estadoCambiadoPorUsuarioId = estadoCambiadoPorUsuarioId;
    }

    public Long getVersionWorkflow() {
        return versionWorkflow;
    }

    public void setVersionWorkflow(Long versionWorkflow) {
        this.versionWorkflow = versionWorkflow;
    }

    public List<SwimlaneDef> getSwimlanes() {
        return swimlanes;
    }

    public void setSwimlanes(List<SwimlaneDef> swimlanes) {
        this.swimlanes = swimlanes == null ? new ArrayList<>() : swimlanes;
    }
}

