package bo.edu.uagrm.backend.workflow.collab;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Colaboración simple existente por SSE.
 * Se mantiene como fallback liviano además del nuevo WebSocket.
 */
@RestController
@RequestMapping("/api/admin/politicas")
public class PoliticaCollabController {

    private final WorkflowCollaborationPermissionService permissionService;
    private final PoliticaCollabHub hub;

    public PoliticaCollabController(
            WorkflowCollaborationPermissionService permissionService,
            PoliticaCollabHub hub
    ) {
        this.permissionService = permissionService;
        this.hub = hub;
    }

    @GetMapping("/{politicaId}/events")
    public SseEmitter events(
            @PathVariable String politicaId,
            @RequestParam String usuarioId
    ) {
        permissionService.validarAccesoEditor(politicaId, usuarioId);
        return hub.subscribe(politicaId);
    }
}
