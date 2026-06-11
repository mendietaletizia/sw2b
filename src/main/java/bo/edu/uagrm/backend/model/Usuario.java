package bo.edu.uagrm.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "usuarios")
public class Usuario {

    @Id
    private String id;
    private String nombre;
    private String correo;

    @JsonIgnore
    private String password;
    private String rolId;
    private String areaId;

    /** Si es null o true, el usuario puede iniciar sesión (compatibilidad con documentos antiguos). */
    private Boolean activo;

    public Usuario() {
    }

    public Usuario(String nombre, String correo, String password, String rolId, String areaId) {
        this.nombre = nombre;
        this.correo = correo;
        this.password = password;
        this.rolId = rolId;
        this.areaId = areaId;
        this.activo = true;
    }

    /** CU1: considera activo a los documentos sin campo en MongoDB. */
    public boolean esActivo() {
        return activo == null || Boolean.TRUE.equals(activo);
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

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRolId() {
        return rolId;
    }

    public void setRolId(String rolId) {
        this.rolId = rolId;
    }

    public String getAreaId() {
        return areaId;
    }

    public void setAreaId(String areaId) {
        this.areaId = areaId;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }
}