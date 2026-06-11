package bo.edu.uagrm.backend.administracion.repository;

import bo.edu.uagrm.backend.model.Area;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * CU3 - Gestionar áreas.
 */
public interface AreaRepository extends MongoRepository<Area, String> {

    Optional<Area> findByNombre(String nombre);

    Optional<Area> findByNombreIgnoreCase(String nombre);
}

