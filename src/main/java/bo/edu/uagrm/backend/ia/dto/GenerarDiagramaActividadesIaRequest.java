package bo.edu.uagrm.backend.ia.dto;

import java.util.List;

public record GenerarDiagramaActividadesIaRequest(
        String texto,
        String politicaNombre,
        List<String> areasDisponibles,
        List<String> funcionariosDisponibles
) {
}
