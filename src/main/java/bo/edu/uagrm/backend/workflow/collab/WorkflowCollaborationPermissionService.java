package bo.edu.uagrm.backend.workflow.collab;

import bo.edu.uagrm.backend.administracion.repository.RolRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.model.Rol;
import bo.edu.uagrm.backend.model.Usuario;
import bo.edu.uagrm.backend.workflow.model.EstadoPoliticaNegocio;
import bo.edu.uagrm.backend.workflow.model.PoliticaNegocio;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class WorkflowCollaborationPermissionService {

    private static final Logger log = LoggerFactory.getLogger(WorkflowCollaborationPermissionService.class);

    private final PoliticaNegocioRepository politicaRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;

    public WorkflowCollaborationPermissionService(
            PoliticaNegocioRepository politicaRepository,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository
    ) {
        this.politicaRepository = politicaRepository;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    public PoliticaNegocio validarAccesoEditor(String politicaId, String usuarioId) {
        PoliticaNegocio politica = politicaRepository.findById(politicaId)
                .orElseThrow(() -> new NotFoundException("Política de negocio no encontrada"));
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException("La colaboración solo está disponible cuando la política está en estado EDICIÓN.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado"));
        Rol rol = rolRepository.findById(usuario.getRolId())
                .orElseThrow(() -> new BadRequestException("Rol no encontrado"));
        String nombreRol = rol.getNombre() == null ? "" : rol.getNombre().trim();
        if (!"ADMIN".equalsIgnoreCase(nombreRol) && !"ADMINISTRADOR".equalsIgnoreCase(nombreRol)) {
            throw new BadRequestException("Solo administradores pueden colaborar en el editor");
        }

        boolean permitido = usuarioId.equals(politica.getCreadorUsuarioId())
                || (politica.getColaboradoresUsuarioIds() != null && politica.getColaboradoresUsuarioIds().contains(usuarioId));
        if (!permitido) {
            throw new BadRequestException("Sin permiso para colaborar en esta política");
        }

        log.debug("Permiso de colaboración válido para usuario {} en política {}", usuarioId, politicaId);
        return politica;
    }
}
