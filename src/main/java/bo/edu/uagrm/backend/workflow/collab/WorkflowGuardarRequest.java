package bo.edu.uagrm.backend.workflow.collab;

import jakarta.validation.constraints.NotBlank;

public record WorkflowGuardarRequest(
        @NotBlank(message = "El usuarioId es obligatorio.")
        String usuarioId,
        Long versionWorkflow
) {
}
