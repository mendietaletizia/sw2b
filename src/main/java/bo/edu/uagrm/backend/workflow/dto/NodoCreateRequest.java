package bo.edu.uagrm.backend.workflow.dto;

import bo.edu.uagrm.backend.workflow.model.TipoNodoFlujo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** CU7/CU9 — Alta de nodo; {@code responsableUsuarioId} solo aplica si {@code tipo} es ACTIVIDAD (usuario FUNCIONARIO activo). */
public record NodoCreateRequest(
        @NotNull(message = "El tipo es obligatorio")
        TipoNodoFlujo tipo,
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,
        String descripcion,
        String responsableUsuarioId,
        Double posX,
        Double posY,
        String laneId,
        String areaId
) {
}

