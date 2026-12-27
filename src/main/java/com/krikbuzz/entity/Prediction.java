package com.krikbuzz.entity;

import com.krikbuzz.domain.PredictionScorer;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "predictions")
public class Prediction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "match_id")
    private String matchId;
    @Column(name = "user_id")
    private Long userId;
    private int innings;
    @Column(name = "over_no")
    private int overNo;
    /** The match's reset_seq when the pick was made, so each new demo round can be predicted again. */
    @Column(name = "round_seq")
    private long roundSeq;
    private String bucket;
    private int points;
    private boolean settled;
    @Column(name = "actual_runs")
    private Integer actualRuns;
    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    protected Prediction() { }

    public Prediction(String matchId, Long userId, long roundSeq, int innings, int overNo, String bucket) {
        this.matchId = matchId;
        this.userId = userId;
        this.innings = innings;
        this.overNo = overNo;
        this.roundSeq = roundSeq;
        this.bucket = bucket;
    }

    public void settle(int runs) {
        actualRuns = runs;
        points = PredictionScorer.score(bucket, runs);
        settled = true;
    }

    /** The innings ended before this over was bowled, so nobody scores. */
    public void voidPrediction() {
        points = 0;
        settled = true;
    }

    public Long getId() { return id; }
    public String getMatchId() { return matchId; }
    public int getInnings() { return innings; }
    public int getOverNo() { return overNo; }
    public String getBucket() { return bucket; }
    public int getPoints() { return points; }
    public boolean isSettled() { return settled; }
    public Integer getActualRuns() { return actualRuns; }
}
