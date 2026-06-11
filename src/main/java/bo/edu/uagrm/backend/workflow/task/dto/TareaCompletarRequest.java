package bo.edu.uagrm.backend.workflow.task.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record TareaCompletarRequest(
        Map<String, Object> respuestasFormulario,
        @NotBlank(message = "registroTexto es obligatorio")
        String registroTexto
) {
}

