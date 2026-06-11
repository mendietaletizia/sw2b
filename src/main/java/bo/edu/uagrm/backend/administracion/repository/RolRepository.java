package bo.edu.uagrm.backend.administracion.repository;

import bo.edu.uagrm.backend.model.Rol;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * CU2 - Gestionar roles.
 */
public interface RolRepository extends MongoRepository<Rol, String> {

    Optional<Rol> findByNombre(String nombre);

    /** Nombre único sin distinguir mayúsculas/minúsculas (CU2). */
    Optional<Rol> findByNombreIgnoreCase(String nombre);
}

