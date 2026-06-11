package bo.edu.uagrm.backend.workflow.dto;

import java.util.List;

/**
 * CU10 — Resultado de {@code GET .../validacion-workflow}: {@code valido} es {@code true} solo si {@code errores}
 * está vacío; {@code advertencias} puede usarse para avisos no bloqueantes (reservado).
 */
public record WorkflowValidacionResult(boolean valido, List<String> errores, List<String> advertencias) {
}
