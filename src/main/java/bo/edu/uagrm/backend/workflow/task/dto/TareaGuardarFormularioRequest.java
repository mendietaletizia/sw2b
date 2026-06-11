package bo.edu.uagrm.backend.workflow.task.dto;

import java.util.Map;

public record TareaGuardarFormularioRequest(
        Map<String, Object> respuestasFormulario,
        String registroTexto
) {
}

