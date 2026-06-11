package bo.edu.uagrm.backend.workflow.dto;

import bo.edu.uagrm.backend.workflow.model.EstadoPoliticaNegocio;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * CU11 — Cuerpo de {@code PATCH .../estado}: nuevo estado y usuario que ejecuta el cambio (auditoría).
 */
public record CambiarEstadoPoliticaRequest(
        @NotNull(message = "El estado es obligatorio")
        EstadoPoliticaNegocio estado,
        @NotBlank(message = "El usuario que realiza el cambio de estado es obligatorio.")
        String usuarioCambioEstadoId
) {
}

