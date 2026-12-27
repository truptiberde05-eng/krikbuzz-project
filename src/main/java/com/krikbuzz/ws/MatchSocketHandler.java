package com.krikbuzz.ws;

import com.krikbuzz.domain.ReplayHub;
import com.krikbuzz.dto.Views.MatchView;
import com.krikbuzz.service.MatchQueryService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** /ws?matchId=demo&since=0 : replays missed deliveries, then streams new ones. */
@Component
public class MatchSocketHandler extends TextWebSocketHandler {
    private final LiveFeed feed;
    private final MatchQueryService query;
    private final Map<String, ReplayHub.Subscriber> subscribers = new ConcurrentHashMap<>();

    public MatchSocketHandler(LiveFeed feed, MatchQueryService query) {
        this.feed = feed;
        this.query = query;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        var params = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams();
        String matchId = params.getFirst("matchId");
        long since;
        MatchView match;
        try {
            since = Math.max(0, Long.parseLong(params.getFirst("since") == null ? "0" : params.getFirst("since")));
            match = query.view(matchId);
        } catch (RuntimeException e) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Unknown match or bad 'since'"));
            return;
        }
        // A client ahead of the server (database was re-created) starts again from the last reset.
        if (since > match.lastSeq()) since = match.resetSeq();

        WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(session, 10_000, 1024 * 1024);
        String hello = feed.toJson(Map.of("type", "hello", "lastSeq", match.lastSeq(),
                "resetSeq", match.resetSeq(), "match", match));
        ReplayHub.Subscriber subscriber = feed.hub().subscribe(matchId, since, hello,
                payload -> safe.sendMessage(new TextMessage(payload)));
        subscribers.put(session.getId(), subscriber);
        if (!session.isOpen()) remove(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) { remove(session); }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable error) throws IOException {
        remove(session);
        session.close();
    }

    private void remove(WebSocketSession session) {
        feed.hub().unsubscribe(subscribers.remove(session.getId()));
    }
}
