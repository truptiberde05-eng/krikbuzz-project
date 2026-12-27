package com.krikbuzz.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "players")
public class Player {
    @Id
    private Long id;
    @Column(name = "match_id")
    private String matchId;
    @Column(name = "team_index")
    private int teamIndex;
    @Column(name = "batting_order")
    private int battingOrder;
    private String name;
    private boolean bowler;

    protected Player() { }

    public Long getId() { return id; }
    public int getTeamIndex() { return teamIndex; }
    public String getName() { return name; }
    public boolean isBowler() { return bowler; }
}
