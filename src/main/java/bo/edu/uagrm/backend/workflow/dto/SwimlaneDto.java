package bo.edu.uagrm.backend.workflow.dto;

import bo.edu.uagrm.backend.workflow.model.TipoSwimlane;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Carril del editor de actividades (persistido en la política).
 * Campos {@code tipo}, {@code referenciaId}, {@code color} y {@code activo} son opcionales en JSON para compatibilidad;
 * el servicio aplica valores por defecto.
 */
public record SwimlaneDto(
        @NotBlank(message = "El id del carril es obligatorio")
        String id,
        @NotBlank(message = "El nombre del carril es obligatorio")
        String nombre,
        @NotNull(message = "El orden es obligatorio")
        Integer orden,
        TipoSwimlane tipo,
        String referenciaId,
        String color,
        Boolean activo
) {
}
