
package com.krikbuzz.domain;

public class BatterStats {
    private int runs;
    private int balls;
    private int fours;
    private int sixes;
    private boolean out;

    void add(int scored, boolean faced) {
        runs += scored;
        if (faced) balls++;
        if (scored == 4) fours++;
        if (scored == 6) sixes++;
    }

    void markOut() {
        out = true;
    }

    public int getRuns() { return runs; }
    public int getBalls() { return balls; }
    public int getFours() { return fours; }
    public int getSixes() { return sixes; }
    public boolean isOut() { return out; }

    public double getStrikeRate() {
        return balls == 0 ? 0.0 : runs * 100.0 / balls;
    }
}
