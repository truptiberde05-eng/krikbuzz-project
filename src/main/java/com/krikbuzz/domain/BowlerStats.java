
package com.krikbuzz.domain;

public class BowlerStats {
    private int legalBalls;
    private int runs;
    private int wickets;

    void add(boolean legal, int conceded, boolean wicket) {
        if (legal) legalBalls++;
        runs += conceded;
        if (wicket) wickets++;
    }

    public int getLegalBalls() { return legalBalls; }
    public int getRuns() { return runs; }
    public int getWickets() { return wickets; }

    /** Cricket notation: 3.4 means 3 overs and 4 balls. */
    public String getOvers() {
        return legalBalls / 6 + "." + legalBalls % 6;
    }

    /** Bowling economy per over. */
    public double getEconomy() {
        return legalBalls == 0 ? 0.0 : runs * 6.0 / legalBalls;
    }
}
