package com.krikbuzz.controller;

import com.krikbuzz.dto.Requests;
import com.krikbuzz.dto.Views.*;
import com.krikbuzz.security.AuthUser;
import com.krikbuzz.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final MatchQueryService query;
    private final PredictionService predictions;
    private final ChatService chat;
    private final AskService ask;
    private final SimulatorService simulator;
    private final ScoringService scoring;
    private final SummaryService summaries;

    public MatchController(MatchQueryService query, PredictionService predictions, ChatService chat,
                           AskService ask, SimulatorService simulator, ScoringService scoring,
                           SummaryService summaries) {
        this.query = query;
        this.predictions = predictions;
        this.chat = chat;
        this.ask = ask;
        this.simulator = simulator;
        this.scoring = scoring;
        this.summaries = summaries;
    }

    @GetMapping
    List<MatchView> list() { return query.list(); }

    @GetMapping("/{id}")
    MatchView one(@PathVariable String id) { return query.view(id); }

    @GetMapping("/{id}/balls")
    BallsView balls(@PathVariable String id, @RequestParam(defaultValue = "0") long since) {
        return query.balls(id, since);
    }

    @GetMapping("/{id}/summary")
    List<SummaryView> summary(@PathVariable String id) {
        query.require(id);
        return summaries.latest(id);
    }

    @PostMapping("/{id}/predictions")
    @ResponseStatus(HttpStatus.CREATED)
    PredictionView predict(@PathVariable String id, @AuthenticationPrincipal AuthUser user,
                           @Valid @RequestBody Requests.PredictionRequest request) {
        return predictions.submit(id, user.id(), request);
    }

    @GetMapping("/{id}/leaderboard")
    List<LeaderboardRow> leaderboard(@PathVariable String id) { return predictions.leaderboard(id); }

    @GetMapping("/{id}/chat")
    List<ChatView> chatHistory(@PathVariable String id) { return chat.recent(id); }

    @PostMapping("/{id}/chat")
    @ResponseStatus(HttpStatus.CREATED)
    ChatView chat(@PathVariable String id, @AuthenticationPrincipal AuthUser user,
                  @Valid @RequestBody Requests.Chat request) {
        return chat.post(id, user, request.message());
    }

    /** Admin only (enforced in SecurityConfig). */
    @DeleteMapping("/{id}/chat/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void hideChat(@PathVariable String id, @PathVariable Long messageId) { chat.hide(id, messageId); }

    @PostMapping("/{id}/ask")
    AskView ask(@PathVariable String id, @AuthenticationPrincipal AuthUser user,
                @Valid @RequestBody Requests.Ask request) {
        return ask.ask(id, user.id(), request.question());
    }

    /** Admin only (enforced in SecurityConfig). */
    @PostMapping("/{id}/simulate")
    MatchView simulate(@PathVariable String id, @Valid @RequestBody(required = false) Requests.Simulate request) {
        query.require(id);
        String action = request == null || request.action() == null ? "START" : request.action();
        switch (action) {
            case "STOP" -> simulator.stop(id);
            case "STEP" -> simulator.step(id);
            case "RESET" -> {
                simulator.stop(id);
                scoring.reset(id);
            }
            default -> simulator.start(id, request == null ? null : request.intervalMs());
        }
        return query.view(id);
    }
}
