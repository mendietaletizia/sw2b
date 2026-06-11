package bo.edu.uagrm.backend.ia.dto;

public record CampoDetectadoIaResponse(
        String nombre,
        String valor,
        int confianza
) {
}
