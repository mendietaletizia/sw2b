package bo.edu.uagrm.backend.workflow.form.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Definición de una columna dentro de un campo {@link TipoCampoFormulario#MATRIZ}.
 */
public class ColumnaMatrizFormularioDef {

    @NotBlank(message = "key de columna es obligatorio")
    private String key;

    @NotBlank(message = "label de columna es obligatorio")
    private String label;

    @NotNull(message = "tipo de columna es obligatorio")
    private TipoColumnaMatrizFormulario tipo;

    private boolean requerido;

    private List<String> opciones = new ArrayList<>();

    public ColumnaMatrizFormularioDef() {
    }

    public ColumnaMatrizFormularioDef(String key, String label, TipoColumnaMatrizFormulario tipo, boolean requerido, List<String> opciones) {
        this.key = key;
        this.label = label;
        this.tipo = tipo;
        this.requerido = requerido;
        this.opciones = opciones == null ? new ArrayList<>() : opciones;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public TipoColumnaMatrizFormulario getTipo() {
        return tipo;
    }

    public void setTipo(TipoColumnaMatrizFormulario tipo) {
        this.tipo = tipo;
    }

    public boolean isRequerido() {
        return requerido;
    }

    public void setRequerido(boolean requerido) {
        this.requerido = requerido;
    }

    public List<String> getOpciones() {
        return opciones;
    }

    public void setOpciones(List<String> opciones) {
        this.opciones = opciones == null ? new ArrayList<>() : opciones;
    }
}

