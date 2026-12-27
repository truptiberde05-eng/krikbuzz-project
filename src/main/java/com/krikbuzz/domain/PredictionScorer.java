package com.krikbuzz.domain;

import java.util.List;

/** Runs in an over are predicted as a bucket. Correct: 10 points. Adjacent: 3. Otherwise: 0. */
public final class PredictionScorer {
    public static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    private PredictionScorer() { }

    public static String bucketOf(int runs) {
        return runs <= 5 ? BUCKETS.get(0) : runs <= 10 ? BUCKETS.get(1) : BUCKETS.get(2);
    }

    public static int score(String predicted, int actualRuns) {
        int p = BUCKETS.indexOf(predicted);
        if (p < 0) throw new IllegalArgumentException("Unknown bucket " + predicted);
        int distance = Math.abs(p - BUCKETS.indexOf(bucketOf(actualRuns)));
        return distance == 0 ? 10 : distance == 1 ? 3 : 0;
    }
}
