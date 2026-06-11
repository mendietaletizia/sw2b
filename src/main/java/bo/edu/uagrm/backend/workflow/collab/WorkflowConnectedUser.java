package bo.edu.uagrm.backend.workflow.collab;

public record WorkflowConnectedUser(
        String usuarioId,
        String usuarioNombre,
        String usuarioRol,
        String estado
) {
}
