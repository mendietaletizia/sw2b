package bo.edu.uagrm.backend.workflow.task.dto;

import jakarta.validation.constraints.NotBlank;

public record TareaCreateRequest(
        @NotBlank(message = "nodoId es obligatorio")
        String nodoId,
        @NotBlank(message = "asignadoUsuarioId es obligatorio")
        String asignadoUsuarioId
) {
}

