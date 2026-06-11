package bo.edu.uagrm.backend.dto.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioCreateRequest(
        @NotBlank(message = "El nombre es obligatorio")
        String nombre,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        String correo,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
        String password,

        @NotBlank(message = "El rolId es obligatorio")
        String rolId,

        /** Obligatorio salvo rol CLIENTE (usuarios externos sin área interna). */
        String areaId,

        /** Si es null, se asume activo (true). */
        Boolean activo
) {
    /** Normaliza cadenas vacías antes de la validación Bean Validation. */
    public UsuarioCreateRequest {
        if (areaId != null && areaId.isBlank()) {
            areaId = null;
        }
    }
}

