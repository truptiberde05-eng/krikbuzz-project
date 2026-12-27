package com.krikbuzz.service;

import com.krikbuzz.domain.*;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.repository.*;
import com.krikbuzz.ws.LiveFeed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/** The only place that changes a match: records deliveries, settles predictions, resets. */
@Service
public class ScoringService {
    private final MatchQueryService query;
    private final BallRepository balls;
    private final MatchRepository matches;
    private final PredictionRepository predictions;
    private final MatchLocks locks;
    private final TransactionTemplate tx;
    private final LiveFeed feed;
    private final CommentaryService commentary;
    private final SummaryService summaries;

    public ScoringService(MatchQueryService query, BallRepository balls, MatchRepository matches,
                          PredictionRepository predictions, MatchLocks locks, TransactionTemplate tx,
                          LiveFeed feed, CommentaryService commentary, SummaryService summaries) {
        this.query = query;
        this.balls = balls;
        this.matches = matches;
        this.predictions = predictions;
        this.locks = locks;
        this.tx = tx;
        this.feed = feed;
        this.commentary = commentary;
        this.summaries = summaries;
    }

    /**
     * Bowls one delivery. {@code choose} receives "is this a free hit" and returns what happened.
     * Returns empty when the match is already over.
     */
    public Optional<Ball> bowl(String matchId, Function<Boolean, BallInput> choose) {
        return locks.withLock(matchId, () -> {
            // The transaction commits before anyone is told about the delivery.
            Runnable[] afterCommit = new Runnable[1];
            Ball saved = tx.execute(status -> {
                Match match = query.require(matchId);
                MatchState state = query.state(match);
                if (state.isComplete()) return null;
                BallRecord record = state.apply(choose.apply(state.current().isFreeHit()));
                Ball ball = balls.save(new Ball(matchId, match.nextSeq(), record));
                InningsState played = state.innings(record.innings());
                settle(matchId, played, record.overNumber());
                if (played.isComplete()) {
                    long round = match.getResetSeq();
                    String team = record.innings() == 1 ? match.getTeamA() : match.getTeamB();
                    afterCommit[0] = () -> summaries.submit(matchId, round, played, team, query.names(matchId));
                }
                match.setStatus(state.isComplete() ? "COMPLETED" : "LIVE");
                matches.save(match);
                return ball;
            });
            if (saved == null) return Optional.empty();
            feed.publishBalls(matchId);
            feed.send(matchId, Map.of("type", "score", "match", query.view(matchId)));
            commentary.submit(saved);
            if (afterCommit[0] != null) afterCommit[0].run();
            return Optional.of(saved);
        });
    }

    private void settle(String matchId, InningsState innings, int over) {
        boolean overDone = innings.getLegalBalls() >= over * 6;
        if (!overDone && !innings.isComplete()) return;
        for (Prediction p : predictions.findByMatchIdAndInningsAndSettledFalse(matchId, innings.getNumber())) {
            if (p.getOverNo() <= over) {
                p.settle(innings.runsInOver(p.getOverNo()));
            } else if (innings.isComplete()) {
                p.voidPrediction();
            }
        }
    }

    /** Admin reset: clears the deliveries, predictions and summaries of a match. Sequence numbers keep increasing. */
    public void reset(String matchId) {
        restart(matchId, true);
    }

    /** Starts the next demo round. Points and summaries from earlier rounds are kept. */
    public void nextRound(String matchId) {
        restart(matchId, false);
    }

    private void restart(String matchId, boolean wipeHistory) {
        locks.withLock(matchId, () -> {
            tx.executeWithoutResult(status -> {
                balls.deleteMatchBalls(matchId);
                if (wipeHistory) {
                    predictions.deleteMatchPredictions(matchId);
                    summaries.clear(matchId);
                }
                // Reload after the bulk deletes, then change the match.
                Match match = query.require(matchId);
                match.reset();
                matches.save(match);
            });
            var view = query.view(matchId);
            feed.send(matchId, Map.of("type", "reset", "resetSeq", view.resetSeq(), "match", view));
            return null;
        });
    }
}
