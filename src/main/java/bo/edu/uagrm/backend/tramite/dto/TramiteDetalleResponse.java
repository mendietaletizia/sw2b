package bo.edu.uagrm.backend.tramite.dto;

import java.util.List;

public record TramiteDetalleResponse(
        TramiteResponse tramite,
        List<HistorialTramiteResponse> historial
) {
}

