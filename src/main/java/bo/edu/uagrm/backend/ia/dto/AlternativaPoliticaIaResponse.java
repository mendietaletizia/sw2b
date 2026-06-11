package bo.edu.uagrm.backend.ia.dto;

public record AlternativaPoliticaIaResponse(
        String politicaId,
        String nombre,
        int confianza
) {
}
