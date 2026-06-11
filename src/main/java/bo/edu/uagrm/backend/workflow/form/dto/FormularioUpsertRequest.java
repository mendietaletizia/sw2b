package bo.edu.uagrm.backend.workflow.form.dto;

import bo.edu.uagrm.backend.workflow.form.model.CampoFormularioDef;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record FormularioUpsertRequest(
        @NotBlank(message = "titulo es obligatorio")
        String titulo,
        @Valid
        @NotEmpty(message = "campos no puede estar vacío")
        List<CampoFormularioDef> campos
) {
}

