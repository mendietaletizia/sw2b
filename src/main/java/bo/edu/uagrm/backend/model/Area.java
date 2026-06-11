package bo.edu.uagrm.backend.model;

import jakarta.validation.constraints.NotBlank;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "areas")
public class Area {

    @Id
    private String id;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;
    private String descripcion;

    /**
     * Estado del área para el CU3 (disponible / no disponible para nuevas asociaciones).
     * null o true = activa (compatibilidad con documentos sin campo).
     */
    private Boolean activa;

    public Area() {
    }

    public Area(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.activa = true;
    }

    public boolean esActiva() {
        return activa == null || Boolean.TRUE.equals(activa);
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

    public Boolean getActiva() {
        return activa;
    }

    public void setActiva(Boolean activa) {
        this.activa = activa;
    }
}