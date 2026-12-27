package com.krikbuzz.service;

import com.krikbuzz.domain.MatchState;
import com.krikbuzz.dto.Requests;
import com.krikbuzz.dto.Views.LeaderboardRow;
import com.krikbuzz.dto.Views.PredictionView;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Prediction;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.PredictionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

@Service
public class PredictionService {
    private final PredictionRepository predictions;
    private final MatchQueryService query;
    private final MatchLocks locks;
    private final TransactionTemplate tx;

    public PredictionService(PredictionRepository predictions, MatchQueryService query, MatchLocks locks,
                             TransactionTemplate tx) {
        this.predictions = predictions;
        this.query = query;
        this.locks = locks;
        this.tx = tx;
    }

    /** Holding the match lock means the over cannot start while the prediction is being saved. */
    public PredictionView submit(String matchId, Long userId, Requests.PredictionRequest request) {
        return locks.withLock(matchId, () -> tx.execute(status -> {
            Match match = query.require(matchId);
            MatchState state = query.state(match);
            int innings = request.innings();
            int over = request.over();
            if (over > state.oversLimit()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "over: this match has " + state.oversLimit() + " overs");
            }
            if (!state.acceptsPrediction(innings, over)) {
                throw new ApiException(HttpStatus.CONFLICT, "Predictions are locked for that over");
            }
            if (predictions.existsByUserIdAndMatchIdAndRoundSeqAndInningsAndOverNo(
                    userId, matchId, match.getResetSeq(), innings, over)) {
                throw new ApiException(HttpStatus.CONFLICT, "You have already predicted this over");
            }
            return view(predictions.saveAndFlush(new Prediction(matchId, userId, match.getResetSeq(),
                    innings, over, request.bucket())));
        }));
    }

    public List<LeaderboardRow> leaderboard(String matchId) {
        query.require(matchId);
        List<LeaderboardRow> rows = new ArrayList<>();
        long previous = -1;
        int rank = 0;
        for (Object[] r : predictions.leaderboard(matchId)) {
            long points = ((Number) r[2]).longValue();
            // Equal points share a rank.
            if (points != previous) rank = rows.size() + 1;
            previous = points;
            rows.add(new LeaderboardRow(rank, (Long) r[0], (String) r[1], points,
                    ((Number) r[3]).longValue(), ((Number) r[4]).longValue(),
                    accuracy(((Number) r[4]).longValue(), ((Number) r[5]).longValue())));
        }
        return rows;
    }

    /** Percentage of scored picks that hit the right bucket, to one decimal place. */
    private static double accuracy(long hits, long scored) {
        return scored == 0 ? 0 : Math.round(hits * 1000.0 / scored) / 10.0;
    }

    public List<PredictionView> mine(Long userId) {
        return predictions.findTop50ByUserIdOrderByIdDesc(userId).stream().map(PredictionService::view).toList();
    }

    private static PredictionView view(Prediction p) {
        return new PredictionView(p.getId(), p.getMatchId(), p.getInnings(), p.getOverNo(), p.getBucket(),
                p.isSettled(), p.getPoints(), p.getActualRuns());
    }
}
