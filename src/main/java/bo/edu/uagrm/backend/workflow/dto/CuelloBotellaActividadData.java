package bo.edu.uagrm.backend.workflow.dto;

public record CuelloBotellaActividadData(
        String nodoId,
        String politicaId,
        String politicaNombre,
        String nombreActividad,
        String area,
        String responsable,
        int tareasPendientes,
        double tiempoPromedioHoras,
        double tiempoMaximoHoras,
        int tareasFinalizadas
) {
}
