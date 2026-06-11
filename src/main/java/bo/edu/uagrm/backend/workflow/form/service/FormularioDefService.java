package bo.edu.uagrm.backend.workflow.form.service;

import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.workflow.form.dto.FormularioResponse;
import bo.edu.uagrm.backend.workflow.form.dto.FormularioUpsertRequest;
import bo.edu.uagrm.backend.workflow.form.model.FormularioDef;
import bo.edu.uagrm.backend.workflow.form.repository.FormularioDefRepository;
import bo.edu.uagrm.backend.workflow.model.EstadoPoliticaNegocio;
import bo.edu.uagrm.backend.workflow.model.NodoFlujo;
import bo.edu.uagrm.backend.workflow.repository.NodoFlujoRepository;
import bo.edu.uagrm.backend.workflow.repository.PoliticaNegocioRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FormularioDefService {

    private final FormularioDefRepository formularioRepository;
    private final PoliticaNegocioRepository politicaRepository;
    private final NodoFlujoRepository nodoRepository;

    public FormularioDefService(
            FormularioDefRepository formularioRepository,
            PoliticaNegocioRepository politicaRepository,
            NodoFlujoRepository nodoRepository
    ) {
        this.formularioRepository = formularioRepository;
        this.politicaRepository = politicaRepository;
        this.nodoRepository = nodoRepository;
    }

    public FormularioResponse upsert(String politicaId, String nodoId, FormularioUpsertRequest request) {
        var politica = politicaRepository.findById(politicaId)
                .orElseThrow(() -> new NotFoundException("Política de negocio no encontrada"));
        if (politica.getEstado() != EstadoPoliticaNegocio.EDICION) {
            throw new BadRequestException("Solo se puede editar formularios cuando la política está en estado EDICION");
        }

        NodoFlujo nodo = nodoRepository.findById(nodoId)
                .orElseThrow(() -> new NotFoundException("Nodo no encontrado"));
        if (!politicaId.equals(nodo.getPoliticaId())) {
            throw new BadRequestException("El nodo no pertenece a la política");
        }

        FormularioDef formulario = formularioRepository.findByPoliticaIdAndNodoId(politicaId, nodoId)
                .orElseGet(() -> new FormularioDef(politicaId, nodoId, request.titulo().trim(), request.campos()));

        formulario.setTitulo(request.titulo().trim());
        formulario.setCampos(request.campos());
        formulario.touch();

        return toResponse(formularioRepository.save(formulario));
    }

    public FormularioResponse obtenerPorNodo(String politicaId, String nodoId) {
        return formularioRepository.findByPoliticaIdAndNodoId(politicaId, nodoId)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Formulario no encontrado para el nodo"));
    }

    public List<FormularioResponse> listarPorPolitica(String politicaId) {
        if (!politicaRepository.existsById(politicaId)) {
            throw new NotFoundException("Política de negocio no encontrada");
        }
        return formularioRepository.findByPoliticaId(politicaId).stream().map(this::toResponse).toList();
    }

    private FormularioResponse toResponse(FormularioDef f) {
        return new FormularioResponse(
                f.getId(),
                f.getPoliticaId(),
                f.getNodoId(),
                f.getTitulo(),
                f.getCampos(),
                f.getCreatedAt(),
                f.getUpdatedAt()
        );
    }
}

