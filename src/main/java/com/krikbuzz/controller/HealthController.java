package com.krikbuzz.controller;

import com.krikbuzz.repository.MatchRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {
    private final MatchRepository matches;

    public HealthController(MatchRepository matches) { this.matches = matches; }

    /** {"status":"ok"} when the database answers, 503 otherwise. */
    @GetMapping("/api/health")
    ResponseEntity<Map<String, String>> health() {
        try {
            matches.count();
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(503).body(Map.of("status", "down"));
        }
    }
}
