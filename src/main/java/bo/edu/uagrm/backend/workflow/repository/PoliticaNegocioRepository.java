package bo.edu.uagrm.backend.workflow.repository;

import bo.edu.uagrm.backend.workflow.model.PoliticaNegocio;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PoliticaNegocioRepository extends MongoRepository<PoliticaNegocio, String> {
    List<PoliticaNegocio> findByCreadorUsuarioId(String creadorUsuarioId);

    /** CU5 — nombre único sin distinguir mayúsculas. */
    Optional<PoliticaNegocio> findByNombreIgnoreCase(String nombre);
}

