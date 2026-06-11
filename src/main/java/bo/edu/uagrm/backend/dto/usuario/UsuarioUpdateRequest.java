package bo.edu.uagrm.backend.dto.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UsuarioUpdateRequest(
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        String correo,

        @NotBlank(message = "El rolId es obligatorio")
        String rolId,

        /** Obligatorio salvo rol CLIENTE. */
        String areaId,

        /** Si es null, no se modifica el estado activo. */
        Boolean activo
) {
    public UsuarioUpdateRequest {
        if (areaId != null && areaId.isBlank()) {
            areaId = null;
        }
    }
}

