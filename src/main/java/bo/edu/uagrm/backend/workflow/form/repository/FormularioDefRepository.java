package bo.edu.uagrm.backend.workflow.form.repository;

import bo.edu.uagrm.backend.workflow.form.model.FormularioDef;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface FormularioDefRepository extends MongoRepository<FormularioDef, String> {
    List<FormularioDef> findByPoliticaId(String politicaId);

    Optional<FormularioDef> findByPoliticaIdAndNodoId(String politicaId, String nodoId);
}

