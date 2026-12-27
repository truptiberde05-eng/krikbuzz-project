package com.krikbuzz.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.ai.LlmClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Uses a local stand-in for the Groq server, so no key or internet is needed. */
class LlmFallbackTest {

    private HttpServer server(int status, String body) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return server;
    }

    private LlmClient client(HttpServer server, String key, int perMinute) {
        return new LlmClient(key, "test-model", "http://127.0.0.1:" + server.getAddress().getPort(),
                perMinute, new ObjectMapper(), 1000, 2000);
    }

    @Test
    void readsTheReplyText() throws IOException {
        HttpServer s = server(200, "{\"choices\":[{\"message\":{\"content\":\"ALLOW\"}}]}");
        assertEquals("ALLOW", client(s, "k", 8).generate("i", "q", false).orElseThrow());
        s.stop(0);
    }

    @Test
    void returnsEmptyWithoutKeyOnQuotaErrorAndOnBadJson() throws IOException {
        HttpServer quota = server(429, "{}");
        assertTrue(client(quota, "", 8).generate("i", "q", false).isEmpty());
        assertTrue(client(quota, "k", 8).generate("i", "q", false).isEmpty());
        quota.stop(0);
        HttpServer broken = server(200, "not json");
        assertTrue(client(broken, "k", 8).generate("i", "q", false).isEmpty());
        broken.stop(0);
    }
}
