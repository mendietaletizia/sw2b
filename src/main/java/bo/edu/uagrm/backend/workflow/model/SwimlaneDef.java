package bo.edu.uagrm.backend.workflow.model;

/**
 * Carril (swimlane) del diagrama de actividades asociado a una política.
 */
public class SwimlaneDef {

    private String id;
    private String nombre;
    private int orden;
    /** Por defecto {@link TipoSwimlane#MANUAL} si no se persiste (documentos antiguos). */
    private TipoSwimlane tipo = TipoSwimlane.MANUAL;
    /** Si {@code tipo} es {@link TipoSwimlane#AREA}: id de área. Si {@link TipoSwimlane#ACTOR}: id de usuario. */
    private String referenciaId;
    /** Color de cabecera del carril (hex, ej. #e0e7ff), opcional. */
    private String color;
    private boolean activo = true;

    public SwimlaneDef() {
    }

    public SwimlaneDef(String id, String nombre, int orden) {
        this.id = id;
        this.nombre = nombre;
        this.orden = orden;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getOrden() {
        return orden;
    }

    public void setOrden(int orden) {
        this.orden = orden;
    }

    public TipoSwimlane getTipo() {
        return tipo != null ? tipo : TipoSwimlane.MANUAL;
    }

    public void setTipo(TipoSwimlane tipo) {
        this.tipo = tipo != null ? tipo : TipoSwimlane.MANUAL;
    }

    public String getReferenciaId() {
        return referenciaId;
    }

    public void setReferenciaId(String referenciaId) {
        this.referenciaId = referenciaId;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
