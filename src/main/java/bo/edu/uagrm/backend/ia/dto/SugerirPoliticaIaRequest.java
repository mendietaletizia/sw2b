package bo.edu.uagrm.backend.ia.dto;

import java.util.List;

public record SugerirPoliticaIaRequest(
        String texto,
        List<PoliticaIaLite> politicas
) {
}
