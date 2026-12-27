package com.krikbuzz.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "matches")
public class Match {
    @Id
    private String id;
    private String title;
    @Column(name = "team_a")
    private String teamA;
    @Column(name = "team_b")
    private String teamB;
    private String venue;
    private String status;
    @Column(name = "overs_limit")
    private int oversLimit;
    @Column(name = "last_seq")
    private long lastSeq;
    @Column(name = "reset_seq")
    private long resetSeq;

    protected Match() { }

    /** Sequence numbers only ever increase, even after a match is reset. */
    public long nextSeq() { return ++lastSeq; }

    public void reset() {
        resetSeq = lastSeq;
        status = "LIVE";
    }

    public void setStatus(String status) { this.status = status; }
    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getTeamA() { return teamA; }
    public String getTeamB() { return teamB; }
    public String getVenue() { return venue; }
    public String getStatus() { return status; }
    public int getOversLimit() { return oversLimit; }
    public long getLastSeq() { return lastSeq; }
    public long getResetSeq() { return resetSeq; }
}
