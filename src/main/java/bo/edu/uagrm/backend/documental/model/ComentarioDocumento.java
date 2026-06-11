package bo.edu.uagrm.backend.documental.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "comentarios_documento")
public class ComentarioDocumento {
    @Id
    private String id;

    @Indexed
    private String documentoId;

    private String usuarioId;
    private String usuarioNombre;
    private String comentario;
    private Instant fechaComentario;

    public ComentarioDocumento() {
    }

    public ComentarioDocumento(String documentoId, String usuarioId, String usuarioNombre, String comentario) {
        this.documentoId = documentoId;
        this.usuarioId = usuarioId;
        this.usuarioNombre = usuarioNombre;
        this.comentario = comentario;
        this.fechaComentario = Instant.now();
    }

    public String getId() { return id; }
    public String getDocumentoId() { return documentoId; }
    public String getUsuarioId() { return usuarioId; }
    public String getUsuarioNombre() { return usuarioNombre; }
    public String getComentario() { return comentario; }
    public Instant getFechaComentario() { return fechaComentario; }
}
