package bo.edu.uagrm.backend.ia.dto;

import java.util.List;

public record SugerirPoliticaIaResponse(
        String politicaSugeridaId,
        String politicaSugeridaNombre,
        int confianza,
        String motivo,
        List<AlternativaPoliticaIaResponse> alternativas,
        String motor,
        String mensaje
) {
}
