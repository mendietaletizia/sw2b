package bo.edu.uagrm.backend.workflow.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/** CU6 — Cuerpo del PUT al actualizar datos generales en estado EDITAR. */
public record PoliticaUpdateRequest(
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,
        String descripcion,
        List<String> colaboradoresUsuarioIds,
        List<SwimlaneDto> swimlanes
) {
    public PoliticaUpdateRequest {
        if (descripcion != null && descripcion.isBlank()) {
            descripcion = null;
        }
    }
}

