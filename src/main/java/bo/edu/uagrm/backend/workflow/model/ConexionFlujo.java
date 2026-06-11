package bo.edu.uagrm.backend.workflow.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "conexiones_flujo")
public class ConexionFlujo {

    @Id
    private String id;

    @NotBlank(message = "El politicaId es obligatorio")
    private String politicaId;

    @NotBlank(message = "El desdeNodoId es obligatorio")
    private String desdeNodoId;

    @NotBlank(message = "El hastaNodoId es obligatorio")
    private String hastaNodoId;

    @NotNull(message = "El tipo es obligatorio")
    private TipoConexionFlujo tipo;

    private String condicionEtiqueta;

    private Instant createdAt;

    public ConexionFlujo() {
    }

    public ConexionFlujo(String politicaId, String desdeNodoId, String hastaNodoId, TipoConexionFlujo tipo, String condicionEtiqueta) {
        this.politicaId = politicaId;
        this.desdeNodoId = desdeNodoId;
        this.hastaNodoId = hastaNodoId;
        this.tipo = tipo;
        this.condicionEtiqueta = condicionEtiqueta;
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

    public String getDesdeNodoId() {
        return desdeNodoId;
    }

    public void setDesdeNodoId(String desdeNodoId) {
        this.desdeNodoId = desdeNodoId;
    }

    public String getHastaNodoId() {
        return hastaNodoId;
    }

    public void setHastaNodoId(String hastaNodoId) {
        this.hastaNodoId = hastaNodoId;
    }

    public TipoConexionFlujo getTipo() {
        return tipo;
    }

    public void setTipo(TipoConexionFlujo tipo) {
        this.tipo = tipo;
    }

    public String getCondicionEtiqueta() {
        return condicionEtiqueta;
    }

    public void setCondicionEtiqueta(String condicionEtiqueta) {
        this.condicionEtiqueta = condicionEtiqueta;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

