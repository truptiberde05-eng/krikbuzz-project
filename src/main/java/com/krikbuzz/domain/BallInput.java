package com.krikbuzz.domain;

/**
 * What happened on one delivery, before any match rules are applied.
 *
 * @param runsBat      runs scored off the bat
 * @param extra        type of extra, or NONE
 * @param extraRuns    all extra runs, including the 1-run penalty for a wide or no-ball
 * @param wicket       type of dismissal, or NONE
 * @param nonStrikerOut true only when the non-striker is run out
 */
public record BallInput(int runsBat, ExtraType extra, int extraRuns, WicketType wicket, boolean nonStrikerOut) {

    public static BallInput runs(int runs) {
        return new BallInput(runs, ExtraType.NONE, 0, WicketType.NONE, false);
    }

    public static BallInput extra(ExtraType type, int extraRuns) {
        return new BallInput(0, type, extraRuns, WicketType.NONE, false);
    }

    public static BallInput out(WicketType type) {
        return new BallInput(0, ExtraType.NONE, 0, type, false);
    }

    public boolean isLegal() {
        return extra != ExtraType.WIDE && extra != ExtraType.NO_BALL;
    }

    public int totalRuns() {
        return runsBat + extraRuns;
    }

    /** Runs the batters physically ran. Used to decide whether the strike changes. */
    public int runsRun() {
        return switch (extra) {
            case WIDE -> extraRuns - 1;
            case NO_BALL, NONE -> runsBat;
            case BYE, LEG_BYE -> extraRuns;
        };
    }
}
