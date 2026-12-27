package com.krikbuzz.service;

import com.krikbuzz.ai.LlmClient;
import com.krikbuzz.domain.BallInput;
import com.krikbuzz.domain.TextRules;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.ws.LiveFeed;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.concurrent.*;

/** Writes commentary for every delivery on a background thread, so scoring never waits for AI. */
@Service
public class CommentaryService {
    private static final Logger log = LoggerFactory.getLogger(CommentaryService.class);
    private static final String INSTRUCTION = """
            You are a cricket commentator. Write ONE short, lively sentence reacting to the delivery given.
            Do not state any number, score or statistic. Do not name any player. Plain text only.""";

    private final LlmClient llm;
    private final BallRepository balls;
    private final MatchQueryService query;
    private final LiveFeed feed;
    private final TransactionTemplate tx;
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(1000), new ThreadPoolExecutor.DiscardOldestPolicy());

    public CommentaryService(LlmClient llm, BallRepository balls, MatchQueryService query,
                             LiveFeed feed, TransactionTemplate tx) {
        this.llm = llm;
        this.balls = balls;
        this.query = query;
        this.feed = feed;
        this.tx = tx;
    }

    public void submit(Ball ball) {
        worker.execute(() -> {
            try {
                write(ball);
            } catch (RuntimeException e) {
                log.warn("Commentary failed for ball {}", ball.getSeq(), e);
            }
        });
    }

    /** Deliveries left without commentary (server stopped, queue full) are filled in at startup. */
    public void backfill() {
        balls.findByCommentaryIsNullOrderBySeqAsc().forEach(this::submit);
    }

    private void write(Ball ball) {
        var names = query.names(ball.getMatchId());
        BallInput input = ball.toInput();
        String fact = TextRules.describe(names.get(ball.getBowlerId()), names.get(ball.getStrikerId()), input);
        // The free Groq tier has a daily cap, so AI colour is only requested while someone is watching.
        boolean watched = feed.hub() == null || feed.hub().subscriberCount() > 0;
        var ai = (watched
                ? llm.generate(INSTRUCTION, "Delivery result: " + fact.substring(fact.indexOf(',') + 2), true)
                : java.util.Optional.<String>empty())
                .filter(text -> TextRules.isSafeColour(text, input));
        String text = fact + " " + ai.orElseGet(() -> TextRules.fallbackColour(ball.getSeq(), input));
        String source = ai.isPresent() ? "GROQ" : "FALLBACK";

        Integer updated = tx.execute(s -> balls.saveCommentary(ball.getId(), text, source));
        if (updated != null && updated > 0) {
            feed.send(ball.getMatchId(), Map.of("type", "commentary", "seq", ball.getSeq(),
                    "commentary", text, "source", source));
        }
    }

    @PreDestroy
    void stop() { worker.shutdownNow(); }
}
