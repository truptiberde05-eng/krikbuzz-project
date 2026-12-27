package com.krikbuzz.dto;

import java.time.Instant;
import java.util.List;

/** JSON returned by the API and sent over the WebSocket. */
public final class Views {
    private Views() { }

    public record UserView(Long id, String name, String username, String email, String role) { }
    public record AuthView(String token, UserView user) { }
    public record BatterView(String name, int runs, int balls, int fours, int sixes, boolean out) { }
    public record BowlerView(String name, String overs, int runs, int wickets) { }
    public record InningsView(int number, String battingTeam, int runs, int wickets, String overs,
                              double runRate, int extras, Integer target, Double requiredRunRate,
                              List<BatterView> batters, List<BowlerView> bowlers) { }
    public record MatchView(String id, String title, String teamA, String teamB, String venue, String status,
                            int oversLimit, long lastSeq, long resetSeq, int currentInnings,
                            List<InningsView> innings, BatterView striker, BatterView nonStriker,
                            BowlerView bowler, boolean freeHit, int openPredictionOver, String result,
                            boolean simulating) { }
    public record BallView(long seq, int innings, int overNumber, int ballInOver, String label,
                           String striker, String nonStriker, String bowler, int runsBat, String extraType,
                           int extraRuns, String wicketType, String dismissed, boolean freeHit,
                           String commentary, String commentarySource, Instant createdAt) { }
    public record BallsView(String matchId, long since, long lastSeq, long resetSeq, List<BallView> balls) { }
    public record PredictionView(Long id, String matchId, int innings, int overNumber, String bucket,
                                 boolean settled, int points, Integer actualRuns) { }
    public record LeaderboardRow(int rank, Long userId, String username, long points,
                                 long predictions, long exactHits, double accuracy) { }
    public record SummaryView(int innings, String battingTeam, List<String> highlights, String source) { }
    public record ChatView(Long id, String username, String message, Instant createdAt) { }
    public record AskView(String question, String answer, String source, List<String> facts) { }
}
