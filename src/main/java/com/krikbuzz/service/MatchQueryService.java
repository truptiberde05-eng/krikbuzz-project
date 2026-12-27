package com.krikbuzz.service;

import com.krikbuzz.domain.*;
import com.krikbuzz.dto.Views.*;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Player;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** Reads matches and builds the scoreboard from the stored deliveries. */
@Service
public class MatchQueryService {
    private final MatchRepository matches;
    private final PlayerRepository players;
    private final BallRepository balls;
    private final SimulationFlags flags;
    private final Map<String, List<Player>> squadCache = new ConcurrentHashMap<>();

    public MatchQueryService(MatchRepository matches, PlayerRepository players, BallRepository balls,
                             SimulationFlags flags) {
        this.matches = matches;
        this.players = players;
        this.balls = balls;
        this.flags = flags;
    }

    public Match require(String matchId) {
        return matches.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match not found"));
    }

    public List<MatchView> list() {
        return matches.findAll().stream()
                .sorted(Comparator.comparing((Match m) -> !m.getStatus().equals("LIVE")).thenComparing(Match::getId))
                .map(this::view).toList();
    }

    private List<Player> squad(String matchId) {
        return squadCache.computeIfAbsent(matchId, players::findByMatchIdOrderByTeamIndexAscBattingOrderAsc);
    }

    public Map<Long, String> names(String matchId) {
        return squad(matchId).stream().collect(Collectors.toMap(Player::getId, Player::getName));
    }

    /** Rebuilds the match by replaying every stored delivery through the scoring rules. */
    public MatchState state(Match match) {
        MatchState state = new MatchState(team(match, 0), team(match, 1), match.getOversLimit());
        for (Ball ball : balls.findByMatchIdOrderBySeqAsc(match.getId())) state.apply(ball.toInput());
        return state;
    }

    private Squad team(Match match, int index) {
        List<Player> team = squad(match.getId()).stream().filter(p -> p.getTeamIndex() == index).toList();
        return new Squad(team.stream().map(Player::getId).toList(),
                team.stream().filter(Player::isBowler).map(Player::getId).toList());
    }

    public MatchView view(String matchId) { return view(require(matchId)); }

    private MatchView view(Match m) {
        MatchState state = state(m);
        Map<Long, String> names = names(m.getId());
        InningsState now = state.current();
        List<InningsView> innings = state.allInnings().stream().map(i -> inningsView(m, i, names)).toList();
        BatterView striker = batter(now, now.getStrikerId(), names);
        BatterView nonStriker = batter(now, now.getNonStrikerId(), names);
        BowlerView bowler = null;
        if (!now.isComplete()) {
            BowlerStats s = now.getBowlers().getOrDefault(now.currentBowlerId(), new BowlerStats());
            bowler = new BowlerView(names.get(now.currentBowlerId()), s.getOvers(), s.getRuns(), s.getWickets());
        }
        return new MatchView(m.getId(), m.getTitle(), m.getTeamA(), m.getTeamB(), m.getVenue(), m.getStatus(),
                m.getOversLimit(), m.getLastSeq(), m.getResetSeq(), now.getNumber(), innings, striker, nonStriker,
                bowler, now.isFreeHit(), state.openPredictionOver(), result(m, state), flags.isRunning(m.getId()));
    }

    private BatterView batter(InningsState innings, long id, Map<Long, String> names) {
        BatterStats s = innings.getBatters().get(id);
        return new BatterView(names.get(id), s.getRuns(), s.getBalls(), s.getFours(), s.getSixes(), s.isOut());
    }

    private InningsView inningsView(Match m, InningsState in, Map<Long, String> names) {
        Double required = null;
        int ballsLeft = in.getOversLimit() * 6 - in.getLegalBalls();
        if (in.getTarget() != null && ballsLeft > 0 && !in.isComplete()) {
            required = Math.round((in.getTarget() - in.getRuns()) * 600.0 / ballsLeft) / 100.0;
        }
        List<BatterView> batters = in.getBatters().keySet().stream().map(id -> batter(in, id, names)).toList();
        List<BowlerView> bowlers = in.getBowlers().entrySet().stream()
                .map(e -> new BowlerView(names.get(e.getKey()), e.getValue().getOvers(),
                        e.getValue().getRuns(), e.getValue().getWickets())).toList();
        return new InningsView(in.getNumber(), in.getNumber() == 1 ? m.getTeamA() : m.getTeamB(), in.getRuns(),
                in.getWickets(), in.overs(), in.runRate(), in.getExtras(), in.getTarget(), required, batters, bowlers);
    }

    private String result(Match m, MatchState state) {
        if (!state.isComplete()) return null;
        InningsState second = state.innings(2);
        int first = state.innings(1).getRuns();
        if (second.getRuns() > first) return m.getTeamB() + " won by " + (10 - second.getWickets()) + " wickets";
        if (second.getRuns() < first) return m.getTeamA() + " won by " + (first - second.getRuns()) + " runs";
        return "Match tied";
    }

    public BallView ballView(Ball b, Map<Long, String> names) {
        var in = b.toInput();
        return new BallView(b.getSeq(), b.getInnings(), b.getOverNo(), b.getBallInOver(),
                (b.getOverNo() - 1) + "." + b.getBallInOver(), names.get(b.getStrikerId()),
                names.get(b.getNonStrikerId()), names.get(b.getBowlerId()), in.runsBat(), in.extra().name(),
                in.extraRuns(), in.wicket().name(), b.getDismissedId() == null ? null : names.get(b.getDismissedId()),
                b.isFreeHit(), b.getCommentary(), b.getCommentarySource(), b.getCreatedAt());
    }

    public List<BallView> ballsAfter(String matchId, long since) {
        Map<Long, String> names = names(matchId);
        return balls.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since).stream()
                .map(b -> ballView(b, names)).toList();
    }

    public BallsView balls(String matchId, long since) {
        Match m = require(matchId);
        List<BallView> list = ballsAfter(matchId, Math.max(0, since));
        long last = list.isEmpty() ? m.getLastSeq() : Math.max(m.getLastSeq(), list.get(list.size() - 1).seq());
        return new BallsView(matchId, since, last, m.getResetSeq(), list);
    }
}
