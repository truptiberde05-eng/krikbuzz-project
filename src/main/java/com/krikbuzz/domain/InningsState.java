package com.krikbuzz.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The scoring rules for one innings. It is rebuilt by applying the stored deliveries in order. */
public class InningsState {
    private final int number;
    private final Squad batting;
    private final Squad bowling;
    private final int oversLimit;
    private final Integer target;

    private int runs;
    private int wickets;
    private int legalBalls;
    private int extras;
    private int nextBatterIndex = 2;
    private long strikerId;
    private long nonStrikerId;
    private boolean freeHit;
    private int partnershipRuns;
    private int bestPartnershipRuns;
    private List<Long> bestPartnership = List.of();
    private final Map<Long, BatterStats> batters = new LinkedHashMap<>();
    private final Map<Long, BowlerStats> bowlers = new LinkedHashMap<>();
    private final Map<Integer, Integer> runsByOver = new LinkedHashMap<>();
    private final Map<Integer, Integer> wicketsByOver = new LinkedHashMap<>();

    public InningsState(int number, Squad batting, Squad bowling, int oversLimit, Integer target) {
        this.number = number;
        this.batting = batting;
        this.bowling = bowling;
        this.oversLimit = oversLimit;
        this.target = target;
        this.strikerId = batting.batters().get(0);
        this.nonStrikerId = batting.batters().get(1);
        batters.put(strikerId, new BatterStats());
        batters.put(nonStrikerId, new BatterStats());
    }

    public BallRecord apply(BallInput in) {
        if (isComplete()) throw new IllegalStateException("Innings " + number + " is already complete");
        validate(in);

        int over = currentOverNumber();
        int ballInOver = legalBalls % 6 + 1;
        long bowlerId = currentBowlerId();
        long striker = strikerId;
        long nonStriker = nonStrikerId;
        boolean wasFreeHit = freeHit;
        boolean legal = in.isLegal();

        runs += in.totalRuns();
        extras += in.extraRuns();
        runsByOver.merge(over, in.totalRuns(), Integer::sum);
        batters.get(striker).add(in.runsBat(), in.extra() != ExtraType.WIDE);

        boolean bowlerWicket = in.wicket() != WicketType.NONE && in.wicket() != WicketType.RUN_OUT;
        boolean byes = in.extra() == ExtraType.BYE || in.extra() == ExtraType.LEG_BYE;
        bowlers.computeIfAbsent(bowlerId, k -> new BowlerStats())
                .add(legal, byes ? 0 : in.totalRuns(), bowlerWicket);

        partnershipRuns += in.totalRuns();
        if (partnershipRuns > bestPartnershipRuns) {
            bestPartnershipRuns = partnershipRuns;
            bestPartnership = List.of(striker, nonStriker);
        }

        if (in.runsRun() % 2 == 1) swapStrike();

        Long dismissed = null;
        if (in.wicket() != WicketType.NONE) {
            dismissed = in.nonStrikerOut() ? nonStriker : striker;
            wickets++;
            wicketsByOver.merge(over, 1, Integer::sum);
            batters.get(dismissed).markOut();
            replaceBatter(dismissed);
            partnershipRuns = 0;
        }

        if (legal) {
            legalBalls++;
            if (legalBalls % 6 == 0) swapStrike();
        }
        // A no-ball gives a free hit. A wide keeps an existing free hit alive.
        freeHit = in.extra() == ExtraType.NO_BALL || (freeHit && in.extra() == ExtraType.WIDE);

        return new BallRecord(in, number, over, ballInOver, striker, nonStriker, bowlerId, dismissed, wasFreeHit);
    }

    private void validate(BallInput in) {
        if (in.runsBat() < 0 || in.runsBat() > 6 || in.extraRuns() < 0 || in.extraRuns() > 7) {
            throw new IllegalArgumentException("Runs out of range");
        }
        if ((in.extra() == ExtraType.WIDE || in.extra() == ExtraType.NO_BALL) && in.extraRuns() < 1) {
            throw new IllegalArgumentException("Wide and no-ball carry at least 1 extra run");
        }
        if (in.extra() == ExtraType.NONE && in.extraRuns() != 0) {
            throw new IllegalArgumentException("Extra runs need an extra type");
        }
        if (in.runsBat() > 0 && in.extra() != ExtraType.NONE && in.extra() != ExtraType.NO_BALL) {
            throw new IllegalArgumentException("No bat runs on wides, byes or leg byes");
        }
        WicketType w = in.wicket();
        if (w == WicketType.NONE) return;
        if (in.nonStrikerOut() && w != WicketType.RUN_OUT) {
            throw new IllegalArgumentException("Only a run out can dismiss the non-striker");
        }
        if (w != WicketType.RUN_OUT && (in.runsBat() > 0 || in.extra() == ExtraType.BYE
                || in.extra() == ExtraType.LEG_BYE)) {
            throw new IllegalArgumentException("Only a run out can happen while runs are completed");
        }
        if ((in.extra() == ExtraType.NO_BALL || freeHit) && w != WicketType.RUN_OUT) {
            throw new IllegalArgumentException("Only a run out is allowed on a no-ball or free hit");
        }
        if (in.extra() == ExtraType.WIDE && w != WicketType.RUN_OUT && w != WicketType.STUMPED) {
            throw new IllegalArgumentException("Only run out or stumped is allowed on a wide");
        }
    }

    private void replaceBatter(long dismissed) {
        if (wickets >= 10 || nextBatterIndex >= batting.batters().size()) return;
        long incoming = batting.batters().get(nextBatterIndex++);
        batters.put(incoming, new BatterStats());
        if (strikerId == dismissed) strikerId = incoming;
        else nonStrikerId = incoming;
    }

    private void swapStrike() {
        long t = strikerId;
        strikerId = nonStrikerId;
        nonStrikerId = t;
    }

    public boolean isComplete() {
        return wickets >= Math.min(10, batting.batters().size() - 1)
                || legalBalls >= oversLimit * 6
                || (target != null && runs >= target);
    }

    /** 1-based number of the over being bowled, or about to be bowled. */
    public int currentOverNumber() { return legalBalls / 6 + 1; }

    public long currentBowlerId() {
        return bowling.bowlers().get((legalBalls / 6) % bowling.bowlers().size());
    }

    /** True once at least one delivery (legal or not) has been bowled in the current over. */
    public boolean currentOverStarted() { return runsByOver.containsKey(currentOverNumber()); }

    public double runRate() {
        return legalBalls == 0 ? 0 : Math.round(runs * 600.0 / legalBalls) / 100.0;
    }

    public String overs() { return legalBalls / 6 + "." + legalBalls % 6; }

    public int getNumber() { return number; }
    public int getRuns() { return runs; }
    public int getWickets() { return wickets; }
    public int getLegalBalls() { return legalBalls; }
    public int getExtras() { return extras; }
    public int getOversLimit() { return oversLimit; }
    public Integer getTarget() { return target; }
    public long getStrikerId() { return strikerId; }
    public long getNonStrikerId() { return nonStrikerId; }
    public boolean isFreeHit() { return freeHit; }
    public int getBestPartnershipRuns() { return bestPartnershipRuns; }
    public List<Long> getBestPartnership() { return bestPartnership; }
    public Map<Long, BatterStats> getBatters() { return Collections.unmodifiableMap(batters); }
    public Map<Long, BowlerStats> getBowlers() { return Collections.unmodifiableMap(bowlers); }
    public int runsInOver(int over) { return runsByOver.getOrDefault(over, 0); }
    public int wicketsInOver(int over) { return wicketsByOver.getOrDefault(over, 0); }
    public List<Integer> oversStarted() { return new ArrayList<>(runsByOver.keySet()); }
}
