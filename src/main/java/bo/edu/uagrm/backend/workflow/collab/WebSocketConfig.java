package bo.edu.uagrm.backend.workflow.collab;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final WorkflowCollaborationWebSocketHandler workflowHandler;

    public WebSocketConfig(WorkflowCollaborationWebSocketHandler workflowHandler) {
        this.workflowHandler = workflowHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(workflowHandler, "/ws/workflow")
                .setAllowedOriginPatterns("*");
    }
}
