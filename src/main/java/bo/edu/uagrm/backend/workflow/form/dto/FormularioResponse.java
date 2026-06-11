package bo.edu.uagrm.backend.workflow.form.dto;

import bo.edu.uagrm.backend.workflow.form.model.CampoFormularioDef;

import java.time.Instant;
import java.util.List;

public record FormularioResponse(
        String id,
        String politicaId,
        String nodoId,
        String titulo,
        List<CampoFormularioDef> campos,
        Instant createdAt,
        Instant updatedAt
) {
}

