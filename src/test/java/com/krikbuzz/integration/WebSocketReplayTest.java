package com.krikbuzz.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.domain.BallInput;
import com.krikbuzz.service.ScoringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WebSocketReplayTest {
    @LocalServerPort int port;
    @Autowired ScoringService scoring;
    @Autowired ObjectMapper json;

    @BeforeEach
    void freshMatch() { scoring.reset("demo"); }

    private static final class Client extends TextWebSocketHandler {
        final List<String> messages = new CopyOnWriteArrayList<>();
        WebSocketSession session;

        @Override
        protected void handleTextMessage(WebSocketSession s, TextMessage message) {
            messages.add(message.getPayload());
        }
    }

    private Client connect(long since) throws Exception {
        Client client = new Client();
        client.session = new StandardWebSocketClient()
                .execute(client, "ws://localhost:" + port + "/ws?matchId=demo&since=" + since)
                .get(5, TimeUnit.SECONDS);
        return client;
    }

    private List<Long> sequences(Client client) throws Exception {
        List<Long> seqs = new ArrayList<>();
        for (String payload : client.messages) {
            JsonNode node = json.readTree(payload);
            if (node.get("type").asText().equals("ball")) seqs.add(node.get("seq").asLong());
        }
        return seqs;
    }

    private long bowl() {
        return scoring.bowl("demo", h -> BallInput.runs(1)).orElseThrow().getSeq();
    }

    private void awaitBalls(Client client, int count) throws Exception {
        for (int i = 0; i < 200 && sequences(client).size() < count; i++) Thread.sleep(50);
    }

    @Test
    void reconnectReceivesEveryMissedDeliveryInOrder() throws Exception {
        long first = bowl();
        Client before = connect(0);
        awaitBalls(before, 1);
        before.session.close();

        List<Long> missed = new ArrayList<>();
        for (int i = 0; i < 8; i++) missed.add(bowl());

        Client after = connect(first);
        missed.add(bowl());
        awaitBalls(after, missed.size());
        Thread.sleep(200);
        assertEquals(missed, sequences(after));
        after.session.close();
    }

    @Test
    void fiftyClientsAllReceiveEveryDelivery() throws Exception {
        List<Client> clients = new ArrayList<>();
        for (int i = 0; i < 50; i++) clients.add(connect(0));
        List<Long> expected = new ArrayList<>();
        long start = System.nanoTime();
        for (int i = 0; i < 20; i++) expected.add(bowl());
        for (Client c : clients) awaitBalls(c, expected.size());
        System.out.printf("50 clients x 20 balls delivered in %d ms%n", (System.nanoTime() - start) / 1_000_000);
        for (Client c : clients) {
            assertEquals(expected, sequences(c));
            c.session.close();
        }
    }
}
