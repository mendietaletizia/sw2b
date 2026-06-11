package bo.edu.uagrm.backend.workflow.collab;

import java.util.List;
import java.util.Map;

public class WorkflowCollaborationEvent {

    private String politicaId;
    private String usuarioId;
    private String usuarioNombre;
    private String usuarioRol;
    private String tipoEvento;
    private String entidadTipo;
    private String entidadId;
    private String mensaje;
    private String fecha;
    private Map<String, Object> payload;
    private List<WorkflowConnectedUser> usuariosConectados;

    public String getPoliticaId() {
        return politicaId;
    }

    public void setPoliticaId(String politicaId) {
        this.politicaId = politicaId;
    }

    public String getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(String usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public void setUsuarioNombre(String usuarioNombre) {
        this.usuarioNombre = usuarioNombre;
    }

    public String getTipoEvento() {
        return tipoEvento;
    }

    public String getUsuarioRol() {
        return usuarioRol;
    }

    public void setUsuarioRol(String usuarioRol) {
        this.usuarioRol = usuarioRol;
    }

    public void setTipoEvento(String tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public String getEntidadTipo() {
        return entidadTipo;
    }

    public void setEntidadTipo(String entidadTipo) {
        this.entidadTipo = entidadTipo;
    }

    public String getEntidadId() {
        return entidadId;
    }

    public void setEntidadId(String entidadId) {
        this.entidadId = entidadId;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    public void setPayload(Map<String, Object> payload) {
        this.payload = payload;
    }

    public List<WorkflowConnectedUser> getUsuariosConectados() {
        return usuariosConectados;
    }

    public void setUsuariosConectados(List<WorkflowConnectedUser> usuariosConectados) {
        this.usuariosConectados = usuariosConectados;
    }
}
