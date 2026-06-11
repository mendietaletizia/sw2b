package bo.edu.uagrm.backend.workflow.dto;

import bo.edu.uagrm.backend.workflow.model.EstadoPoliticaNegocio;

import java.time.Instant;
import java.util.List;

public record PoliticaResponse(
        String id,
        String nombre,
        String descripcion,
        EstadoPoliticaNegocio estado,
        String creadorUsuarioId,
        List<String> colaboradoresUsuarioIds,
        Instant createdAt,
        Instant updatedAt,
        /** CU11 — Último cambio de estado (puede ser null en políticas antiguas). */
        Instant estadoCambiadoEn,
        String estadoCambiadoPorUsuarioId,
        List<SwimlaneDto> swimlanes,
        Long versionWorkflow
) {
}

