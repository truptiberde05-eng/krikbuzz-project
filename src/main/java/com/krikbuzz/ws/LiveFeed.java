package com.krikbuzz.ws;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.domain.ReplayHub;
import com.krikbuzz.service.MatchQueryService;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Connects the replay hub to the database and turns objects into JSON messages. */
@Component
public class LiveFeed {
    private final ObjectMapper json;
    private final ExecutorService pool = Executors.newFixedThreadPool(8);
    private final ReplayHub hub;

    public LiveFeed(MatchQueryService query, ObjectMapper json) {
        this.json = json;
        this.hub = new ReplayHub((matchId, since) -> query.ballsAfter(matchId, since).stream()
                .map(b -> new ReplayHub.Event(b.seq(), toJson(Map.of("type", "ball", "seq", b.seq(), "ball", b))))
                .toList(), pool);
    }

    public ReplayHub hub() { return hub; }

    public void publishBalls(String matchId) { hub.publish(matchId); }

    public void send(String matchId, Map<String, Object> message) { hub.broadcast(matchId, toJson(message)); }

    public String toJson(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    @PreDestroy
    void stop() { pool.shutdownNow(); }
}
