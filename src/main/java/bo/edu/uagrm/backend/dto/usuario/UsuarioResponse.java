package bo.edu.uagrm.backend.dto.usuario;

public record UsuarioResponse(
        String id,
        String nombre,
        String correo,
        String rolId,
        String rolNombre,
        String areaId,
        String areaNombre,
        boolean activo
) {
}

