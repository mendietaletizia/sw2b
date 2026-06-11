package bo.edu.uagrm.backend.workflow.dto;

public record PuedeEditarPoliticaResponse(
        boolean puedeEditar,
        boolean propietario,
        boolean colaborador,
        String mensaje
) {
}
