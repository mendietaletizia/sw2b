package bo.edu.uagrm.backend.workflow.task.repository;

import bo.edu.uagrm.backend.workflow.task.model.EstadoTarea;
import bo.edu.uagrm.backend.workflow.task.model.Tarea;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TareaRepository extends MongoRepository<Tarea, String> {
    List<Tarea> findByPoliticaId(String politicaId);

    List<Tarea> findByAsignadoUsuarioId(String asignadoUsuarioId);

    List<Tarea> findByAsignadoUsuarioIdAndEstado(String asignadoUsuarioId, EstadoTarea estado);

    List<Tarea> findByTramiteIdAndNodoIdAndAsignadoUsuarioId(String tramiteId, String nodoId, String asignadoUsuarioId);

    List<Tarea> findByTramiteId(String tramiteId);
}

