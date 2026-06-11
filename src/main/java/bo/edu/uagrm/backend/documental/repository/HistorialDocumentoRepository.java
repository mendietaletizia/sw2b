package bo.edu.uagrm.backend.documental.repository;

import bo.edu.uagrm.backend.documental.model.HistorialDocumento;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface HistorialDocumentoRepository extends MongoRepository<HistorialDocumento, String> {
    List<HistorialDocumento> findByDocumentoIdOrderByFechaDesc(String documentoId);
}
