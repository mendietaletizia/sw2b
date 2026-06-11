package bo.edu.uagrm.backend.documental.repository;

import bo.edu.uagrm.backend.documental.model.DocumentoTramite;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DocumentoTramiteRepository extends MongoRepository<DocumentoTramite, String> {
    List<DocumentoTramite> findByTramiteIdOrderByFechaCargaDesc(String tramiteId);
    Optional<DocumentoTramite> findByTramiteIdAndNombreOriginalIgnoreCaseAndEstadoNot(String tramiteId, String nombreOriginal, bo.edu.uagrm.backend.documental.model.EstadoDocumento estado);
}
