package bo.edu.uagrm.backend.workflow.dto;

import jakarta.validation.constraints.NotBlank;

/** CU6 — Cuerpo del POST al crear una política (nombre, descripción opcional, creador). */
public record PoliticaCreateRequest(
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,
        String descripcion,
        @NotBlank(message = "El creadorUsuarioId es obligatorio")
        String creadorUsuarioId
) {
    public PoliticaCreateRequest {
        if (descripcion != null && descripcion.isBlank()) {
            descripcion = null;
        }
    }
}

