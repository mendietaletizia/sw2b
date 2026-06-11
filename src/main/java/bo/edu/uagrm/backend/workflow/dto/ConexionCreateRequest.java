package bo.edu.uagrm.backend.workflow.dto;

import bo.edu.uagrm.backend.workflow.model.TipoConexionFlujo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * CU8 — Cuerpo de {@code POST .../politicas/{id}/conexiones}: origen, destino, tipo de avance;
 * {@code condicionEtiqueta} obligatoria solo si {@code tipo} es
 * {@link bo.edu.uagrm.backend.workflow.model.TipoConexionFlujo#CONDICIONAL}.
 */
public record ConexionCreateRequest(
        @NotBlank(message = "El desdeNodoId es obligatorio")
        String desdeNodoId,
        @NotBlank(message = "El hastaNodoId es obligatorio")
        String hastaNodoId,
        @NotNull(message = "El tipo es obligatorio")
        TipoConexionFlujo tipo,
        String condicionEtiqueta
) {
}

