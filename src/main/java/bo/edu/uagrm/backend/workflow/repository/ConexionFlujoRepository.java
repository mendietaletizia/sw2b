package bo.edu.uagrm.backend.workflow.repository;

import bo.edu.uagrm.backend.workflow.model.ConexionFlujo;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ConexionFlujoRepository extends MongoRepository<ConexionFlujo, String> {
    List<ConexionFlujo> findByPoliticaId(String politicaId);
}

