package bo.edu.uagrm.backend.ia.dto;

import bo.edu.uagrm.backend.workflow.form.model.ColumnaMatrizFormularioDef;
import bo.edu.uagrm.backend.workflow.form.model.TipoCampoFormulario;

import java.util.List;
import java.util.Map;

public record CampoFormularioSugeridoIaResponse(
        String key,
        String label,
        TipoCampoFormulario tipo,
        boolean requerido,
        String placeholder,
        String helpText,
        List<String> opciones,
        Boolean multiple,
        String accept,
        List<ColumnaMatrizFormularioDef> columnas,
        List<Map<String, Object>> filasIniciales
) {
}
