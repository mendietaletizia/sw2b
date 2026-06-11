package bo.edu.uagrm.backend.workflow.repository;

import bo.edu.uagrm.backend.workflow.model.NodoFlujo;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NodoFlujoRepository extends MongoRepository<NodoFlujo, String> {
    List<NodoFlujo> findByPoliticaId(String politicaId);
}

