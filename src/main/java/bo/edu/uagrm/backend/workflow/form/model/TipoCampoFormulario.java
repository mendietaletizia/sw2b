package bo.edu.uagrm.backend.workflow.form.model;

public enum TipoCampoFormulario {
    /** Texto corto (single-line). */
    TEXTO,
    /** Texto largo (multi-line). */
    TEXTO_LARGO,
    NUMERO,
    FECHA,
    /** Compatibilidad: selector simple (lista) en implementación inicial. */
    OPCION,
    /** Selector desplegable. */
    SELECT,
    /** Grupo de radio. */
    RADIO,
    /** Checkbox (booleano) o multi-opción (si hay opciones). */
    CHECKBOX,
    /** Teléfono (string, validación simple en frontend). */
    TELEFONO,
    /** Correo electrónico (string, validación simple en frontend). */
    CORREO,
    /** Archivo adjunto (se referencia a un adjunto del trámite). */
    ARCHIVO,
    /** Matriz/tabla dinámica (array de filas). */
    MATRIZ
}

