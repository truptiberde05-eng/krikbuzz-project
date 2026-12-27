package com.krikbuzz.entity;

import com.krikbuzz.domain.*;
import jakarta.persistence.*;
import java.time.Instant;

/** One stored delivery. The scoreboard is always calculated from these rows. */
@Entity
@Table(name = "balls")
public class Ball {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "match_id")
    private String matchId;
    private long seq;
    private int innings;
    @Column(name = "over_no")
    private int overNo;
    @Column(name = "ball_in_over")
    private int ballInOver;
    @Column(name = "striker_id")
    private long strikerId;
    @Column(name = "non_striker_id")
    private long nonStrikerId;
    @Column(name = "bowler_id")
    private long bowlerId;
    @Column(name = "runs_bat")
    private int runsBat;
    @Enumerated(EnumType.STRING)
    @Column(name = "extra_type")
    private ExtraType extraType;
    @Column(name = "extra_runs")
    private int extraRuns;
    @Enumerated(EnumType.STRING)
    @Column(name = "wicket_type")
    private WicketType wicketType;
    @Column(name = "non_striker_out")
    private boolean nonStrikerOut;
    @Column(name = "dismissed_id")
    private Long dismissedId;
    @Column(name = "free_hit")
    private boolean freeHit;
    private String commentary;
    @Column(name = "commentary_source")
    private String commentarySource;
    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    protected Ball() { }

    public Ball(String matchId, long seq, BallRecord r) {
        this.matchId = matchId;
        this.seq = seq;
        this.innings = r.innings();
        this.overNo = r.overNumber();
        this.ballInOver = r.ballInOver();
        this.strikerId = r.strikerId();
        this.nonStrikerId = r.nonStrikerId();
        this.bowlerId = r.bowlerId();
        this.runsBat = r.input().runsBat();
        this.extraType = r.input().extra();
        this.extraRuns = r.input().extraRuns();
        this.wicketType = r.input().wicket();
        this.nonStrikerOut = r.input().nonStrikerOut();
        this.dismissedId = r.dismissedId();
        this.freeHit = r.freeHit();
    }

    public BallInput toInput() {
        return new BallInput(runsBat, extraType, extraRuns, wicketType, nonStrikerOut);
    }

    public Long getId() { return id; }
    public String getMatchId() { return matchId; }
    public long getSeq() { return seq; }
    public int getInnings() { return innings; }
    public int getOverNo() { return overNo; }
    public int getBallInOver() { return ballInOver; }
    public long getStrikerId() { return strikerId; }
    public long getNonStrikerId() { return nonStrikerId; }
    public long getBowlerId() { return bowlerId; }
    public Long getDismissedId() { return dismissedId; }
    public boolean isFreeHit() { return freeHit; }
    public String getCommentary() { return commentary; }
    public String getCommentarySource() { return commentarySource; }
    public Instant getCreatedAt() { return createdAt; }
}
