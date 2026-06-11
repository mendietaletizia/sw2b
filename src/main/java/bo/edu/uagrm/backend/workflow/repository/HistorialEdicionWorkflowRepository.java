package bo.edu.uagrm.backend.workflow.repository;

import bo.edu.uagrm.backend.workflow.model.HistorialEdicionWorkflow;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface HistorialEdicionWorkflowRepository extends MongoRepository<HistorialEdicionWorkflow, String> {
    List<HistorialEdicionWorkflow> findTop50ByPoliticaIdOrderByFechaDesc(String politicaId);
}
