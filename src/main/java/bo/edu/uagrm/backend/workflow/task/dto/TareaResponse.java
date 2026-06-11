package bo.edu.uagrm.backend.workflow.task.dto;

import bo.edu.uagrm.backend.workflow.task.model.EstadoTarea;

import java.time.Instant;
import java.util.Map;

public record TareaResponse(
        String id,
        String politicaId,
        String nodoId,
        String tramiteId,
        String asignadoUsuarioId,
        EstadoTarea estado,
        Map<String, Object> respuestasFormulario,
        String registroTexto,
        Instant createdAt,
        Instant updatedAt,
        Instant completedAt
) {
}

