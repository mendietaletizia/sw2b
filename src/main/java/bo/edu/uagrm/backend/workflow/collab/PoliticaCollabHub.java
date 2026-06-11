package bo.edu.uagrm.backend.workflow.collab;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * CU20 — Hub simple de colaboración en tiempo real (SSE).
 * Mantiene emisores por política y publica eventos de cambio del gráfico.
 */
@Service
public class PoliticaCollabHub {

    private final Map<String, CopyOnWriteArrayList<SseEmitter>> emittersByPolitica = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String politicaId) {
        // 0 = sin timeout (depende del servidor); usamos 30 min para evitar conexiones eternas.
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        emittersByPolitica.computeIfAbsent(politicaId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable cleanup = () -> {
            List<SseEmitter> list = emittersByPolitica.get(politicaId);
            if (list != null) {
                list.remove(emitter);
            }
        };
        emitter.onCompletion(cleanup);
        emitter.onTimeout(() -> {
            cleanup.run();
            emitter.complete();
        });
        emitter.onError((e) -> {
            cleanup.run();
            emitter.completeWithError(e);
        });

        // evento inicial
        try {
            emitter.send(SseEmitter.event()
                    .name("hello")
                    .data("{\"type\":\"HELLO\",\"politicaId\":\"" + politicaId + "\",\"at\":\"" + Instant.now() + "\"}"));
        } catch (IOException ignored) {
        }

        return emitter;
    }

    public void publishGraphChanged(String politicaId, String kind) {
        List<SseEmitter> list = emittersByPolitica.get(politicaId);
        if (list == null || list.isEmpty()) return;

        String payload = "{\"type\":\"" + (kind == null ? "GRAPH_CHANGED" : kind) + "\",\"politicaId\":\"" + politicaId + "\",\"at\":\"" + Instant.now() + "\"}";
        for (SseEmitter em : list) {
            try {
                em.send(SseEmitter.event().name("event").data(payload));
            } catch (IOException e) {
                list.remove(em);
            }
        }
    }
}

