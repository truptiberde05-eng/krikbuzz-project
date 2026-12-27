package com.krikbuzz.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.domain.SlidingWindowRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Small Groq client (OpenAI-compatible REST API). It never throws: when there is no key, no quota, a timeout or an error,
 * it returns empty and the caller uses its deterministic fallback.
 */
@Component
public class LlmClient {
    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final ObjectMapper json;
    private final HttpClient http;
    private final Duration timeout;
    private final SlidingWindowRateLimiter total;
    private final SlidingWindowRateLimiter background;
    private volatile long pausedUntil;

    public LlmClient(@Value("${app.llm.api-key:}") String apiKey,
                        @Value("${app.llm.model}") String model,
                        @Value("${app.llm.base-url}") String baseUrl,
                        @Value("${app.llm.requests-per-minute:20}") int perMinute,
                        ObjectMapper json,
                        @Value("${app.llm.connect-timeout-ms:3000}") int connectMillis,
                        @Value("${app.llm.timeout-ms:8000}") int timeoutMillis) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectMillis)).build();
        this.timeout = Duration.ofMillis(timeoutMillis);
        this.apiKey = apiKey.trim();
        this.model = model;
        this.baseUrl = baseUrl;
        this.json = json;
        this.total = new SlidingWindowRateLimiter(Math.max(1, perMinute), 60_000, System::currentTimeMillis);
        // Commentary may use only half of the budget, leaving room for moderation and questions.
        this.background = new SlidingWindowRateLimiter(Math.max(1, perMinute / 2), 60_000, System::currentTimeMillis);
    }

    public boolean configured() { return !apiKey.isEmpty(); }

    public Optional<String> generate(String instruction, String input, boolean isBackground) {
        if (!configured() || System.currentTimeMillis() < pausedUntil) return Optional.empty();
        if (isBackground && !background.tryAcquire("g")) return Optional.empty();
        if (!total.tryAcquire("g")) return Optional.empty();
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", model);
            payload.put("messages", List.of(Map.of("role", "system", "content", instruction),
                    Map.of("role", "user", "content", input)));
            payload.put("max_completion_tokens", 1024);
            // gpt-oss models reason before answering; keep that short so replies arrive quickly.
            if (model.contains("gpt-oss")) payload.put("reasoning_effort", "low");
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/openai/v1/chat/completions"))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status != 200) {
                pause(status == 429 ? 60 : status >= 500 ? 15 : 300);
                log.warn("Groq returned HTTP {}; using fallback for a while", status);
                return Optional.empty();
            }
            String result = json.readTree(response.body()).path("choices").path(0).path("message")
                    .path("content").asText("").trim();
            return result.isEmpty() ? Optional.empty() : Optional.of(result);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            pause(15);
            log.warn("Groq call failed: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private void pause(int seconds) { pausedUntil = System.currentTimeMillis() + seconds * 1000L; }
}
