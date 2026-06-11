package bo.edu.uagrm.backend.seguridad.service;

import bo.edu.uagrm.backend.administracion.service.AreaService;
import bo.edu.uagrm.backend.administracion.service.RolService;
import bo.edu.uagrm.backend.administracion.service.UsuarioService;
import bo.edu.uagrm.backend.dto.auth.LoginResponse;
import bo.edu.uagrm.backend.dto.usuario.UsuarioResponse;
import bo.edu.uagrm.backend.model.Area;
import bo.edu.uagrm.backend.model.Rol;
import bo.edu.uagrm.backend.model.Usuario;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * CU1 - Iniciar sesión.
 *
 * Nota: por ahora el "token" es un UUID generado al vuelo (fase parcial).
 * En un siguiente ciclo se puede reemplazar por JWT o sesiones persistentes.
 */
@Service
public class AuthService {

    private final UsuarioService usuarioService;
    private final RolService rolService;
    private final AreaService areaService;

    public AuthService(UsuarioService usuarioService, RolService rolService, AreaService areaService) {
        this.usuarioService = usuarioService;
        this.rolService = rolService;
        this.areaService = areaService;
    }

    public LoginResponse login(String correo, String password) {
        Usuario usuario = usuarioService.autenticar(correo, password);
        String token = UUID.randomUUID().toString();

        Rol rol = rolService.obtenerPorId(usuario.getRolId());
        String areaId = usuario.getAreaId();
        String areaNombre = null;
        if (areaId != null && !areaId.isBlank()) {
            Area area = areaService.obtenerPorId(areaId);
            areaNombre = area.getNombre();
        }

        UsuarioResponse usuarioResponse = new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRolId(),
                rol.getNombre(),
                areaId,
                areaNombre,
                usuario.esActivo()
        );
        return new LoginResponse(token, usuarioResponse);
    }
}

