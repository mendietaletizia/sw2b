package bo.edu.uagrm.backend.dto.auth;

import bo.edu.uagrm.backend.dto.usuario.UsuarioResponse;

public record LoginResponse(
        String token,
        UsuarioResponse usuario
) {
}

