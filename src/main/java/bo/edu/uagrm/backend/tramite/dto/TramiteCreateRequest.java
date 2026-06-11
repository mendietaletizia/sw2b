package bo.edu.uagrm.backend.tramite.dto;

import jakarta.validation.constraints.NotBlank;

public record TramiteCreateRequest(
        @NotBlank(message = "politicaId es obligatorio")
        String politicaId,
        @NotBlank(message = "clienteId es obligatorio")
        String clienteId,
        String observacionGeneral
) {
}

