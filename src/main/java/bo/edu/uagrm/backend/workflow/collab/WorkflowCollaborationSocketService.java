package bo.edu.uagrm.backend.workflow.collab;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WorkflowCollaborationSocketService {

    private static final Logger log = LoggerFactory.getLogger(WorkflowCollaborationSocketService.class);

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    private final Map<String, Map<String, WebSocketSession>> sessionsByPolitica = new ConcurrentHashMap<>();
    private final Map<String, SessionInfo> sessionInfoById = new ConcurrentHashMap<>();

    public void register(WebSocketSession session, String politicaId, String usuarioId, String usuarioNombre, String usuarioRol) throws IOException {
        sessionsByPolitica.computeIfAbsent(politicaId, key -> new ConcurrentHashMap<>()).put(session.getId(), session);
        sessionInfoById.put(session.getId(), new SessionInfo(politicaId, usuarioId, usuarioNombre, usuarioRol));

        WorkflowCollaborationEvent hello = new WorkflowCollaborationEvent();
        hello.setPoliticaId(politicaId);
        hello.setUsuarioId(usuarioId);
        hello.setUsuarioNombre(usuarioNombre);
        hello.setUsuarioRol(usuarioRol);
        hello.setTipoEvento("PRESENCIA_ACTUALIZADA");
        hello.setMensaje("Conectado a colaboración en tiempo real.");
        hello.setFecha(Instant.now().toString());
        hello.setUsuariosConectados(usuariosConectados(politicaId));
        sendToSession(session, hello);

        WorkflowCollaborationEvent connected = new WorkflowCollaborationEvent();
        connected.setPoliticaId(politicaId);
        connected.setUsuarioId(usuarioId);
        connected.setUsuarioNombre(usuarioNombre);
        connected.setUsuarioRol(usuarioRol);
        connected.setTipoEvento("USUARIO_CONECTADO");
        connected.setMensaje(usuarioNombre + " se conectó al editor.");
        connected.setFecha(Instant.now().toString());
        connected.setUsuariosConectados(usuariosConectados(politicaId));
        log.info("Broadcast enviado: usuario conectado {} en política {}", usuarioId, politicaId);
        broadcast(politicaId, connected);
    }

    public void unregister(WebSocketSession session) {
        SessionInfo info = sessionInfoById.remove(session.getId());
        if (info == null) {
            return;
        }

        Map<String, WebSocketSession> sessions = sessionsByPolitica.get(info.politicaId());
        if (sessions != null) {
            sessions.remove(session.getId());
            if (sessions.isEmpty()) {
                sessionsByPolitica.remove(info.politicaId());
            }
        }

        WorkflowCollaborationEvent disconnected = new WorkflowCollaborationEvent();
        disconnected.setPoliticaId(info.politicaId());
        disconnected.setUsuarioId(info.usuarioId());
        disconnected.setUsuarioNombre(info.usuarioNombre());
        disconnected.setUsuarioRol(info.usuarioRol());
        disconnected.setTipoEvento("USUARIO_DESCONECTADO");
        disconnected.setMensaje(info.usuarioNombre() + " salió del editor.");
        disconnected.setFecha(Instant.now().toString());
        disconnected.setUsuariosConectados(usuariosConectados(info.politicaId()));
        log.info("Broadcast enviado: usuario desconectado {} en política {}", info.usuarioId(), info.politicaId());
        broadcast(info.politicaId(), disconnected);
    }

    public void handleIncoming(WebSocketSession session, WorkflowCollaborationEvent event) {
        SessionInfo info = sessionInfoById.get(session.getId());
        if (info == null) {
            return;
        }

        event.setPoliticaId(info.politicaId());
        event.setUsuarioId(info.usuarioId());
        event.setUsuarioNombre(info.usuarioNombre());
        event.setUsuarioRol(info.usuarioRol());
        event.setFecha(Instant.now().toString());
        if (event.getUsuariosConectados() == null) {
            event.setUsuariosConectados(usuariosConectados(info.politicaId()));
        }
        log.debug("Broadcast enviado: {} en política {}", event.getTipoEvento(), info.politicaId());
        broadcast(info.politicaId(), event);
    }

    public void broadcastSystemEvent(String politicaId, String tipoEvento, String mensaje, Map<String, Object> payload) {
        WorkflowCollaborationEvent event = new WorkflowCollaborationEvent();
        event.setPoliticaId(politicaId);
        event.setTipoEvento(tipoEvento);
        event.setUsuarioId("sistema");
        event.setUsuarioNombre("Sistema");
        event.setUsuarioRol("SISTEMA");
        event.setMensaje(mensaje);
        event.setPayload(payload);
        event.setFecha(Instant.now().toString());
        event.setUsuariosConectados(usuariosConectados(politicaId));
        log.info("Broadcast del sistema: {} en política {}", tipoEvento, politicaId);
        broadcast(politicaId, event);
    }

    public void closeInvalid(WebSocketSession session, String reason) throws IOException {
        session.close(CloseStatus.POLICY_VIOLATION.withReason(reason));
    }

    private void broadcast(String politicaId, WorkflowCollaborationEvent event) {
        Map<String, WebSocketSession> sessions = sessionsByPolitica.get(politicaId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }

        String json;
        try {
            json = objectMapper.writeValueAsString(event);
        } catch (Exception ignored) {
            return;
        }

        List<String> stale = new ArrayList<>();
        for (WebSocketSession session : sessions.values()) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(json));
                } else {
                    stale.add(session.getId());
                }
            } catch (IOException ex) {
                stale.add(session.getId());
            }
        }

        for (String sessionId : stale) {
            WebSocketSession session = sessions.get(sessionId);
            if (session != null) {
                unregister(session);
            }
        }
    }

    private void sendToSession(WebSocketSession session, WorkflowCollaborationEvent event) throws IOException {
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(event)));
    }

    private List<WorkflowConnectedUser> usuariosConectados(String politicaId) {
        return sessionInfoById.values().stream()
                .filter(info -> info.politicaId().equals(politicaId))
                .map(info -> new WorkflowConnectedUser(info.usuarioId(), info.usuarioNombre(), info.usuarioRol(), "EDITANDO_AHORA"))
                .distinct()
                .sorted(Comparator.comparing(WorkflowConnectedUser::usuarioNombre))
                .toList();
    }

    private record SessionInfo(String politicaId, String usuarioId, String usuarioNombre, String usuarioRol) {
    }
}
