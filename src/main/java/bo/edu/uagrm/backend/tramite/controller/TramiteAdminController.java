package bo.edu.uagrm.backend.tramite.controller;

import bo.edu.uagrm.backend.tramite.dto.TramiteDetalleResponse;
import bo.edu.uagrm.backend.tramite.dto.TramiteResponse;
import bo.edu.uagrm.backend.tramite.service.TramiteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CU16: seguimiento de trámite por administrador.
 */
@RestController
@RequestMapping("/api/admin/tramites")
public class TramiteAdminController {

    private final TramiteService tramiteService;

    public TramiteAdminController(TramiteService tramiteService) {
        this.tramiteService = tramiteService;
    }

    @GetMapping("/{tramiteId}")
    public TramiteDetalleResponse obtenerDetalle(@PathVariable String tramiteId) {
        return tramiteService.obtenerDetalle(tramiteId);
    }

    @GetMapping
    public List<TramiteResponse> listar(
            @RequestParam(required = false) String clienteId,
            @RequestParam(required = false) String politicaId
    ) {
        return tramiteService.listarAdmin(clienteId, politicaId);
    }
}

