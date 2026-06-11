package bo.edu.uagrm.backend.documental.repository;

import bo.edu.uagrm.backend.documental.model.VersionDocumento;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VersionDocumentoRepository extends MongoRepository<VersionDocumento, String> {
    List<VersionDocumento> findByDocumentoIdOrderByNumeroVersionDesc(String documentoId);
}
