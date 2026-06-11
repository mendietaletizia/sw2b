package bo.edu.uagrm.backend.workflow.form.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "formularios_def")
public class FormularioDef {

    @Id
    private String id;

    @NotBlank(message = "politicaId es obligatorio")
    @Indexed
    private String politicaId;

    @NotBlank(message = "nodoId es obligatorio")
    @Indexed
    private String nodoId;

    @NotBlank(message = "titulo es obligatorio")
    private String titulo;

    @Valid
    @NotEmpty(message = "campos no puede estar vacío")
    private List<CampoFormularioDef> campos = new ArrayList<>();

    private Instant createdAt;
    private Instant updatedAt;

    public FormularioDef() {
    }

    public FormularioDef(String politicaId, String nodoId, String titulo, List<CampoFormularioDef> campos) {
        this.politicaId = politicaId;
        this.nodoId = nodoId;
        this.titulo = titulo;
        this.campos = campos == null ? new ArrayList<>() : campos;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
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

    public String getNodoId() {
        return nodoId;
    }

    public void setNodoId(String nodoId) {
        this.nodoId = nodoId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public List<CampoFormularioDef> getCampos() {
        return campos;
    }

    public void setCampos(List<CampoFormularioDef> campos) {
        this.campos = campos == null ? new ArrayList<>() : campos;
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
}

