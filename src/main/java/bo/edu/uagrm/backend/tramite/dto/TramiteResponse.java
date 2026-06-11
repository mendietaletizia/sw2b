package bo.edu.uagrm.backend.tramite.dto;

import bo.edu.uagrm.backend.tramite.model.AdjuntoTramite;
import bo.edu.uagrm.backend.tramite.model.EstadoTramite;

import java.time.Instant;
import java.util.List;

public record TramiteResponse(
        String id,
        String politicaId,
        String politicaNombre,
        String clienteId,
        EstadoTramite estadoActual,
        String areaActualId,
        String nodoActualId,
        Instant fechaCreacion,
        Instant ultimaActualizacion,
        String observacionGeneral,
        List<AdjuntoTramite> adjuntos
) {
}

