package bo.edu.uagrm.backend.administracion.service;

import bo.edu.uagrm.backend.administracion.repository.AreaRepository;
import bo.edu.uagrm.backend.administracion.repository.RolRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.dto.usuario.UsuarioCreateRequest;
import bo.edu.uagrm.backend.dto.usuario.UsuarioResponse;
import bo.edu.uagrm.backend.dto.usuario.UsuarioUpdateRequest;
import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.model.Area;
import bo.edu.uagrm.backend.model.Rol;
import bo.edu.uagrm.backend.model.Usuario;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * CU4 - Gestionar usuarios.
 *
 * Incluye autenticación básica (usada por CU1) validando contraseña encriptada.
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final AreaRepository areaRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            AreaRepository areaRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.areaRepository = areaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UsuarioResponse crear(UsuarioCreateRequest request) {
        String correoNormalizado = normalizarCorreo(request.correo());
        if (usuarioRepository.existsByCorreo(correoNormalizado)) {
            throw new BadRequestException("Ya existe un usuario con ese correo");
        }
        Rol rol = rolRepository.findById(request.rolId())
                .orElseThrow(() -> new BadRequestException("El rolId no existe"));
        boolean esCliente = esRolCliente(rol);
        boolean esFuncionario = esRolFuncionario(rol);
        String areaId = normalizarAreaId(request.areaId());

        if (esCliente) {
            areaId = null;
        } else {
            if (esFuncionario && areaId == null) {
                throw new BadRequestException("El área es obligatoria para usuarios con rol FUNCIONARIO.");
            }
            if (areaId != null && !areaRepository.existsById(areaId)) {
                throw new BadRequestException("El areaId no existe");
            }
        }

        Usuario usuario = new Usuario(
                request.nombre().trim(),
                correoNormalizado,
                passwordEncoder.encode(request.password()),
                request.rolId(),
                areaId
        );
        usuario.setActivo(request.activo() == null || Boolean.TRUE.equals(request.activo()));

        return toResponse(usuarioRepository.save(usuario));
    }

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(this::toResponse).toList();
    }

    public UsuarioResponse obtenerPorId(String id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
        return toResponse(usuario);
    }

    public UsuarioResponse actualizar(String id, UsuarioUpdateRequest request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));

        String correoNormalizado = normalizarCorreo(request.correo());
        usuarioRepository.findByCorreo(correoNormalizado).ifPresent(otro -> {
            if (!otro.getId().equals(id)) {
                throw new BadRequestException("Ya existe un usuario con ese correo");
            }
        });

        Rol rol = rolRepository.findById(request.rolId())
                .orElseThrow(() -> new BadRequestException("El rolId no existe"));
        boolean esCliente = esRolCliente(rol);
        boolean esFuncionario = esRolFuncionario(rol);
        String areaId = normalizarAreaId(request.areaId());

        if (esCliente) {
            areaId = null;
        } else {
            if (esFuncionario && areaId == null) {
                throw new BadRequestException("El área es obligatoria para usuarios con rol FUNCIONARIO.");
            }
            if (areaId != null && !areaRepository.existsById(areaId)) {
                throw new BadRequestException("El areaId no existe");
            }
        }

        usuario.setNombre(request.nombre().trim());
        usuario.setCorreo(correoNormalizado);
        usuario.setRolId(request.rolId());
        usuario.setAreaId(areaId);
        if (request.activo() != null) {
            usuario.setActivo(request.activo());
        }

        return toResponse(usuarioRepository.save(usuario));
    }

    public void eliminar(String id) {
        if (!usuarioRepository.existsById(id)) {
            throw new NotFoundException("Usuario no encontrado");
        }
        usuarioRepository.deleteById(id);
    }

    /**
     * CU1 - Iniciar sesión (support): valida credenciales contra contraseña encriptada.
     */
    public Usuario autenticar(String correo, String password) {
        Usuario usuario = usuarioRepository.findByCorreo(normalizarCorreo(correo))
                .orElseThrow(() -> new BadRequestException("No existe un usuario registrado con este correo."));
        if (!usuario.esActivo()) {
            throw new BadRequestException("El usuario está inactivo y no puede iniciar sesión.");
        }
        if (!passwordEncoder.matches(password, usuario.getPassword())) {
            throw new BadRequestException("La contraseña es incorrecta.");
        }
        return usuario;
    }

    private UsuarioResponse toResponse(Usuario u) {
        String rolNombre = rolRepository.findById(u.getRolId())
                .orElseThrow(() -> new NotFoundException("Rol no encontrado"))
                .getNombre();
        String areaId = u.getAreaId();
        String areaNombre = null;
        if (areaId != null && !areaId.isBlank()) {
            areaNombre = areaRepository.findById(areaId).map(Area::getNombre).orElse(null);
        }
        return new UsuarioResponse(
                u.getId(),
                u.getNombre(),
                u.getCorreo(),
                u.getRolId(),
                rolNombre,
                areaId,
                areaNombre,
                u.esActivo()
        );
    }

    private static boolean esRolCliente(Rol rol) {
        return rol.getNombre() != null && "CLIENTE".equalsIgnoreCase(rol.getNombre().trim());
    }

    private static boolean esRolFuncionario(Rol rol) {
        return rol.getNombre() != null && "FUNCIONARIO".equalsIgnoreCase(rol.getNombre().trim());
    }

    private static String normalizarAreaId(String areaId) {
        if (areaId == null) {
            return null;
        }
        String t = areaId.trim();
        return t.isEmpty() ? null : t;
    }

    private String normalizarCorreo(String correo) {
        return correo == null ? null : correo.trim().toLowerCase();
    }
}
