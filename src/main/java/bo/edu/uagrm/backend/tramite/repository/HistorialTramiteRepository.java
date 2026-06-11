package bo.edu.uagrm.backend.tramite.repository;

import bo.edu.uagrm.backend.tramite.model.HistorialTramite;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface HistorialTramiteRepository extends MongoRepository<HistorialTramite, String> {
    List<HistorialTramite> findByTramiteIdOrderByFechaAsc(String tramiteId);
}

