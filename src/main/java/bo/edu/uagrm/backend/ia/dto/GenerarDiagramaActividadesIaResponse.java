package bo.edu.uagrm.backend.ia.dto;

import java.util.List;

public record GenerarDiagramaActividadesIaResponse(
        String resumen,
        List<DiagramaIaNodoResponse> nodos,
        List<DiagramaIaConexionResponse> conexiones,
        List<DiagramaIaFormularioSugeridoResponse> formulariosSugeridos,
        List<String> recomendaciones,
        String motor,
        String mensaje
) {
}
