package com.krikbuzz.domain;

import java.util.ArrayList;
import java.util.List;

/** A two-innings limited-overs match. */
public class MatchState {
    private final Squad teamA;
    private final Squad teamB;
    private final int oversLimit;
    private final List<InningsState> innings = new ArrayList<>();

    public MatchState(Squad teamA, Squad teamB, int oversLimit) {
        this.teamA = teamA;
        this.teamB = teamB;
        this.oversLimit = oversLimit;
        innings.add(new InningsState(1, teamA, teamB, oversLimit, null));
    }

    public BallRecord apply(BallInput input) {
        BallRecord record = current().apply(input);
        if (innings.size() == 1 && current().isComplete()) {
            innings.add(new InningsState(2, teamB, teamA, oversLimit, innings.get(0).getRuns() + 1));
        }
        return record;
    }

    public InningsState current() { return innings.get(innings.size() - 1); }

    public InningsState innings(int number) { return innings.get(number - 1); }

    public List<InningsState> allInnings() { return List.copyOf(innings); }

    public boolean isComplete() { return innings.size() == 2 && current().isComplete(); }

    /** A pick is allowed until the over starts: later overs of this innings, or any over of the next one. */
    public boolean acceptsPrediction(int innings, int over) {
        if (isComplete() || innings < 1 || innings > 2 || over < 1 || over > oversLimit) return false;
        int now = current().getNumber();
        if (innings != now) return innings > now;
        int next = openPredictionOver();
        return next > 0 && over >= next;
    }

    public int oversLimit() { return oversLimit; }

    /** The over fans may predict now (it has not started), or 0 if there is none. */
    public int openPredictionOver() {
        if (isComplete()) return 0;
        InningsState in = current();
        int over = in.currentOverStarted() ? in.currentOverNumber() + 1 : in.currentOverNumber();
        return over <= oversLimit ? over : 0;
    }
}
