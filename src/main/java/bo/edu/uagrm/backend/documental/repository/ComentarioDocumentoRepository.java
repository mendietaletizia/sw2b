package bo.edu.uagrm.backend.documental.repository;

import bo.edu.uagrm.backend.documental.model.ComentarioDocumento;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ComentarioDocumentoRepository extends MongoRepository<ComentarioDocumento, String> {
    List<ComentarioDocumento> findByDocumentoIdOrderByFechaComentarioAsc(String documentoId);
}
