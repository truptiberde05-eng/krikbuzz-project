package com.krikbuzz.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "match_id")
    private String matchId;
    @Column(name = "user_id")
    private Long userId;
    private String username;
    private String message;
    private boolean hidden;
    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    protected ChatMessage() { }

    public ChatMessage(String matchId, Long userId, String username, String message) {
        this.matchId = matchId;
        this.userId = userId;
        this.username = username;
        this.message = message;
    }

    public void hide() { hidden = true; }
    public String getMatchId() { return matchId; }
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
