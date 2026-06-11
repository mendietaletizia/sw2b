package bo.edu.uagrm.backend.tramite.repository;

import bo.edu.uagrm.backend.tramite.model.EstadoTramite;
import bo.edu.uagrm.backend.tramite.model.Tramite;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TramiteRepository extends MongoRepository<Tramite, String> {
    List<Tramite> findByClienteId(String clienteId);
    boolean existsByPoliticaId(String politicaId);

    /** CU3 - trámites aún en curso con esta área como posición actual. */
    boolean existsByAreaActualIdAndEstadoActual(String areaActualId, EstadoTramite estadoActual);
}

