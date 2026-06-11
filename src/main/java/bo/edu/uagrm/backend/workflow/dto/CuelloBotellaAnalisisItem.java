package bo.edu.uagrm.backend.workflow.dto;

public record CuelloBotellaAnalisisItem(
        String nodoId,
        String politicaId,
        String politicaNombre,
        String actividad,
        String area,
        String responsable,
        String riesgo,
        String motivo,
        int tareasPendientes,
        int tareasFinalizadas,
        double tiempoPromedioHoras,
        double tiempoMaximoHoras,
        String recomendacion
) {
}
