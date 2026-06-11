package bo.edu.uagrm.backend.administracion.repository;

import bo.edu.uagrm.backend.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * CU4 - Gestionar usuarios.
 */
public interface UsuarioRepository extends MongoRepository<Usuario, String> {
    boolean existsByCorreo(String correo);

    Optional<Usuario> findByCorreo(String correo);

    /** CU2 - comprobar si un rol sigue asignado a usuarios considerados activos. */
    List<Usuario> findByRolId(String rolId);

    /** CU3 - comprobar si un área sigue asignada a usuarios internos. */
    boolean existsByAreaId(String areaId);
}

