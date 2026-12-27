package com.krikbuzz.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Candidate highlights of an innings, each built only from scored deliveries. The first three are the
 * default choice (top scorer, best partnership, best bowler); an AI may pick a different three.
 */
public final class Highlights {
    private Highlights() { }

    public static List<String> candidates(InningsState in, String team, Map<Long, String> names) {
        List<String> out = new ArrayList<>();
        in.getBatters().entrySet().stream()
                .max(Comparator.comparingInt(e -> e.getValue().getRuns()))
                .ifPresent(e -> out.add("%s top-scored for %s with %d from %d balls.".formatted(
                        names.get(e.getKey()), team, e.getValue().getRuns(), e.getValue().getBalls())));
        if (!in.getBestPartnership().isEmpty()) {
            out.add("The best partnership was %d between %s and %s.".formatted(in.getBestPartnershipRuns(),
                    names.get(in.getBestPartnership().get(0)), names.get(in.getBestPartnership().get(1))));
        }
        in.getBowlers().entrySet().stream()
                .max(Comparator.<Map.Entry<Long, BowlerStats>>comparingInt(e -> e.getValue().getWickets())
                        .thenComparingInt(e -> -e.getValue().getRuns()))
                .ifPresent(e -> out.add("%s had the best bowling figures: %d for %d in %s overs.".formatted(
                        names.get(e.getKey()), e.getValue().getWickets(), e.getValue().getRuns(),
                        e.getValue().getOvers())));
        in.oversStarted().stream().max(Comparator.comparingInt(in::runsInOver))
                .ifPresent(o -> out.add("The biggest over was over %d, which cost %d runs.".formatted(o, in.runsInOver(o))));
        out.add("%s finished on %d for %d after %s overs.".formatted(team, in.getRuns(), in.getWickets(), in.overs()));
        return out;
    }
}
