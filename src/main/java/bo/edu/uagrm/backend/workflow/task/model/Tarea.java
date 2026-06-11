package bo.edu.uagrm.backend.workflow.task.model;

import jakarta.validation.constraints.NotBlank;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Document(collection = "tareas")
public class Tarea {

    @Id
    private String id;

    @NotBlank(message = "politicaId es obligatorio")
    @Indexed
    private String politicaId;

    @NotBlank(message = "nodoId es obligatorio")
    @Indexed
    private String nodoId;

    @Indexed
    private String tramiteId; // en FASE 4 se vuelve obligatorio para tareas reales

    @NotBlank(message = "asignadoUsuarioId es obligatorio")
    @Indexed
    private String asignadoUsuarioId;

    private EstadoTarea estado;

    private Map<String, Object> respuestasFormulario = new HashMap<>();

    private String registroTexto;

    private Instant createdAt;
    private Instant updatedAt;
    private Instant completedAt;

    public Tarea() {
    }

    public Tarea(String politicaId, String nodoId, String tramiteId, String asignadoUsuarioId) {
        this.politicaId = politicaId;
        this.nodoId = nodoId;
        this.tramiteId = tramiteId;
        this.asignadoUsuarioId = asignadoUsuarioId;
        this.estado = EstadoTarea.PENDIENTE;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public String getId() {
        return id;
    }

    public String getPoliticaId() {
        return politicaId;
    }

    public String getNodoId() {
        return nodoId;
    }

    public String getTramiteId() {
        return tramiteId;
    }

    public void setTramiteId(String tramiteId) {
        this.tramiteId = tramiteId;
    }

    public String getAsignadoUsuarioId() {
        return asignadoUsuarioId;
    }

    public void setAsignadoUsuarioId(String asignadoUsuarioId) {
        this.asignadoUsuarioId = asignadoUsuarioId;
    }

    public EstadoTarea getEstado() {
        return estado;
    }

    public void setEstado(EstadoTarea estado) {
        this.estado = estado;
    }

    public Map<String, Object> getRespuestasFormulario() {
        return respuestasFormulario;
    }

    public void setRespuestasFormulario(Map<String, Object> respuestasFormulario) {
        this.respuestasFormulario = respuestasFormulario == null ? new HashMap<>() : respuestasFormulario;
    }

    public String getRegistroTexto() {
        return registroTexto;
    }

    public void setRegistroTexto(String registroTexto) {
        this.registroTexto = registroTexto;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public void completar() {
        this.estado = EstadoTarea.COMPLETADA;
        this.completedAt = Instant.now();
        touch();
    }
}

