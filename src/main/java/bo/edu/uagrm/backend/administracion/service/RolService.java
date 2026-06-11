package bo.edu.uagrm.backend.administracion.service;

import bo.edu.uagrm.backend.administracion.repository.RolRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.model.Rol;
import bo.edu.uagrm.backend.model.Usuario;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * CU2 - Gestionar roles.
 */
@Service
public class RolService {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;

    public RolService(RolRepository rolRepository, UsuarioRepository usuarioRepository) {
        this.rolRepository = rolRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Alta de rol: valida nombre obligatorio y duplicidad (ignora mayúsculas).
     */
    public Rol crear(Rol rol) {
        String nombre = normalizarNombre(rol.getNombre());
        if (nombre.isEmpty()) {
            throw new BadRequestException("El nombre del rol es obligatorio.");
        }
        if (rolRepository.findByNombreIgnoreCase(nombre).isPresent()) {
            throw new BadRequestException("Ya existe un rol con ese nombre.");
        }
        Rol nuevo = new Rol(nombre, normalizarDescripcion(rol.getDescripcion()));
        return rolRepository.save(nuevo);
    }

    public List<Rol> listar() {
        return rolRepository.findAll();
    }

    public Rol obtenerPorId(String id) {
        return rolRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Rol no encontrado"));
    }

    public Rol actualizar(String id, Rol rol) {
        Rol existente = obtenerPorId(id);
        String nombre = normalizarNombre(rol.getNombre());
        if (nombre.isEmpty()) {
            throw new BadRequestException("El nombre del rol es obligatorio.");
        }
        rolRepository.findByNombreIgnoreCase(nombre).ifPresent(otro -> {
            if (!otro.getId().equals(id)) {
                throw new BadRequestException("Ya existe un rol con ese nombre.");
            }
        });
        existente.setNombre(nombre);
        existente.setDescripcion(normalizarDescripcion(rol.getDescripcion()));
        return rolRepository.save(existente);
    }

    public void eliminar(String id) {
        obtenerPorId(id);
        boolean hayActivos = usuarioRepository.findByRolId(id).stream().anyMatch(Usuario::esActivo);
        if (hayActivos) {
            throw new BadRequestException(
                    "No se puede eliminar el rol porque hay usuarios activos asignados a él."
            );
        }
        rolRepository.deleteById(id);
    }

    private static String normalizarNombre(String nombre) {
        return nombre == null ? "" : nombre.trim();
    }

    private static String normalizarDescripcion(String descripcion) {
        if (descripcion == null) {
            return null;
        }
        String t = descripcion.trim();
        return t.isEmpty() ? null : t;
    }
}
