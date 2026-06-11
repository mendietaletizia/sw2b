package bo.edu.uagrm.backend.tramite.dto;

import jakarta.validation.constraints.NotBlank;

public record TramiteAvanzarRequest(
        @NotBlank(message = "tareaId es obligatorio")
        String tareaId,
        @NotBlank(message = "usuarioId es obligatorio")
        String usuarioId,
        String observacion
) {
}

