package bo.edu.uagrm.backend.workflow.collab;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class WorkflowCollaborationWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(WorkflowCollaborationWebSocketHandler.class);

    private final WorkflowCollaborationPermissionService permissionService;
    private final WorkflowCollaborationSocketService socketService;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    public WorkflowCollaborationWebSocketHandler(
            WorkflowCollaborationPermissionService permissionService,
            WorkflowCollaborationSocketService socketService
    ) {
        this.permissionService = permissionService;
        this.socketService = socketService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        var params = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams();
        String politicaId = params.getFirst("politicaId");
        String usuarioId = params.getFirst("usuarioId");
        String usuarioRol = params.getFirst("rol");
        if (politicaId == null || politicaId.isBlank() || usuarioId == null || usuarioId.isBlank()) {
            socketService.closeInvalid(session, "Debe indicar politicaId y usuarioId.");
            return;
        }

        var politica = permissionService.validarAccesoEditor(politicaId, usuarioId);
        String usuarioNombre = params.getFirst("usuarioNombre");
        if (usuarioNombre == null || usuarioNombre.isBlank()) {
            usuarioNombre = session.getHandshakeHeaders().getFirst("X-Usuario-Nombre");
        }
        if (usuarioNombre == null || usuarioNombre.isBlank()) {
            usuarioNombre = usuarioId;
        }

        log.info("Usuario conectado a política {}: {} ({})", politica.getId(), usuarioNombre, usuarioId);
        socketService.register(session, politica.getId(), usuarioId, usuarioNombre, usuarioRol);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        WorkflowCollaborationEvent event = objectMapper.readValue(message.getPayload(), WorkflowCollaborationEvent.class);
        log.debug("Evento recibido: {} en sesión {}", event.getTipoEvento(), session.getId());
        socketService.handleIncoming(session, event);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, org.springframework.web.socket.CloseStatus status) {
        log.info("Usuario desconectado: sesión {} ({})", session.getId(), status);
        socketService.unregister(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("Error WebSocket en sesión {}: {}", session.getId(), exception.getMessage());
        socketService.unregister(session);
    }
}
