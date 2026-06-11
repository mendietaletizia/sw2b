package bo.edu.uagrm.backend.workflow.form.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CampoFormularioDef {

    @NotBlank(message = "key es obligatorio")
    private String key;

    @NotBlank(message = "label es obligatorio")
    private String label;

    @NotNull(message = "tipo es obligatorio")
    private TipoCampoFormulario tipo;

    private boolean requerido;

    /** Orden sugerido de visualización (si es null, el frontend respeta el orden de la lista). */
    private Integer orden;

    /** Placeholder opcional (principalmente frontend). */
    private String placeholder;

    /** Texto de ayuda opcional. */
    private String helpText;

    private List<String> opciones = new ArrayList<>();

    /** Campo ARCHIVO: si permite múltiples adjuntos. */
    private Boolean multiple;

    /** Campo ARCHIVO: filtro accept (extensiones/mimetype) sugerido. */
    private String accept;

    /** Campo MATRIZ: definición de columnas. */
    private List<ColumnaMatrizFormularioDef> columnas = new ArrayList<>();

    /** Campo MATRIZ: filas iniciales sugeridas (array de objetos). */
    private List<Map<String, Object>> filasIniciales = new ArrayList<>();

    public CampoFormularioDef() {
    }

    public CampoFormularioDef(String key, String label, TipoCampoFormulario tipo, boolean requerido, List<String> opciones) {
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

    public TipoCampoFormulario getTipo() {
        return tipo;
    }

    public void setTipo(TipoCampoFormulario tipo) {
        this.tipo = tipo;
    }

    public boolean isRequerido() {
        return requerido;
    }

    public void setRequerido(boolean requerido) {
        this.requerido = requerido;
    }

    public Integer getOrden() {
        return orden;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }

    public String getHelpText() {
        return helpText;
    }

    public void setHelpText(String helpText) {
        this.helpText = helpText;
    }

    public List<String> getOpciones() {
        return opciones;
    }

    public void setOpciones(List<String> opciones) {
        this.opciones = opciones == null ? new ArrayList<>() : opciones;
    }

    public Boolean getMultiple() {
        return multiple;
    }

    public void setMultiple(Boolean multiple) {
        this.multiple = multiple;
    }

    public String getAccept() {
        return accept;
    }

    public void setAccept(String accept) {
        this.accept = accept;
    }

    public List<ColumnaMatrizFormularioDef> getColumnas() {
        return columnas;
    }

    public void setColumnas(List<ColumnaMatrizFormularioDef> columnas) {
        this.columnas = columnas == null ? new ArrayList<>() : columnas;
    }

    public List<Map<String, Object>> getFilasIniciales() {
        return filasIniciales;
    }

    public void setFilasIniciales(List<Map<String, Object>> filasIniciales) {
        this.filasIniciales = filasIniciales == null ? new ArrayList<>() : filasIniciales;
    }
}

