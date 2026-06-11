package bo.edu.uagrm.backend.workflow.dto;

import jakarta.validation.constraints.NotBlank;

/** CU9 — Cuerpo de {@code PATCH .../nodos/{nodoId}/responsable} (solo nodos ACTIVIDAD; usuario rol FUNCIONARIO). */
public record AsignarResponsableNodoRequest(
        @NotBlank(message = "El responsableUsuarioId es obligatorio")
        String responsableUsuarioId
) {
}

