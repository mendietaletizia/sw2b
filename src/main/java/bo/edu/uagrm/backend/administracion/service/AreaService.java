package bo.edu.uagrm.backend.administracion.service;

import bo.edu.uagrm.backend.administracion.repository.AreaRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.model.Area;
import bo.edu.uagrm.backend.tramite.model.EstadoTramite;
import bo.edu.uagrm.backend.tramite.repository.TramiteRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * CU3 - Gestionar áreas.
 */
@Service
public class AreaService {

    private final AreaRepository areaRepository;
    private final UsuarioRepository usuarioRepository;
    private final TramiteRepository tramiteRepository;

    public AreaService(
            AreaRepository areaRepository,
            UsuarioRepository usuarioRepository,
            TramiteRepository tramiteRepository
    ) {
        this.areaRepository = areaRepository;
        this.usuarioRepository = usuarioRepository;
        this.tramiteRepository = tramiteRepository;
    }

    public Area crear(Area entrada) {
        String nombre = normalizarNombre(entrada.getNombre());
        if (nombre.isEmpty()) {
            throw new BadRequestException("El nombre del área es obligatorio.");
        }
        if (areaRepository.findByNombreIgnoreCase(nombre).isPresent()) {
            throw new BadRequestException("Ya existe un área con ese nombre.");
        }
        Area area = new Area(nombre, normalizarDescripcion(entrada.getDescripcion()));
        area.setActiva(entrada.getActiva() == null || Boolean.TRUE.equals(entrada.getActiva()));
        return areaRepository.save(area);
    }

    public List<Area> listar() {
        return areaRepository.findAll();
    }

    public Area obtenerPorId(String id) {
        return areaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Área no encontrada"));
    }

    public Area actualizar(String id, Area entrada) {
        Area existente = obtenerPorId(id);
        String nombre = normalizarNombre(entrada.getNombre());
        if (nombre.isEmpty()) {
            throw new BadRequestException("El nombre del área es obligatorio.");
        }
        areaRepository.findByNombreIgnoreCase(nombre).ifPresent(otra -> {
            if (!otra.getId().equals(id)) {
                throw new BadRequestException("Ya existe un área con ese nombre.");
            }
        });
        existente.setNombre(nombre);
        existente.setDescripcion(normalizarDescripcion(entrada.getDescripcion()));
        if (entrada.getActiva() != null) {
            existente.setActiva(entrada.getActiva());
        }
        return areaRepository.save(existente);
    }

    public void eliminar(String id) {
        obtenerPorId(id);
        if (usuarioRepository.existsByAreaId(id)) {
            throw new BadRequestException(
                    "No se puede eliminar el área porque hay usuarios asignados a ella."
            );
        }
        if (tramiteRepository.existsByAreaActualIdAndEstadoActual(id, EstadoTramite.EN_PROCESO)) {
            throw new BadRequestException(
                    "No se puede eliminar el área porque hay trámites en proceso que la tienen como área actual."
            );
        }
        areaRepository.deleteById(id);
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
