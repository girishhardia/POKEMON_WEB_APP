package com.pokesim.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "battle_history")
public class BattleHistoryEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "battle_id", length = 32, nullable = false, unique = true)
    private String battleId;

    @Column(length = 16, nullable = false)
    private String mode;

    @Column(length = 16, nullable = false)
    private String format;

    @Column(name = "winner_side", length = 16)
    private String winnerSide;

    @Column(length = 255)
    private String reason;

    @Column(name = "turns_played", nullable = false)
    private int turnsPlayed;

    @Column(name = "p1_team_json", columnDefinition = "TEXT", nullable = false)
    private String p1TeamJson;

    @Column(name = "p2_team_json", columnDefinition = "TEXT", nullable = false)
    private String p2TeamJson;

    @Column(name = "events_json", columnDefinition = "TEXT")
    private String eventsJson;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    protected BattleHistoryEntity() {
    }

    public BattleHistoryEntity(
            String id,
            String battleId,
            String mode,
            String format,
            String winnerSide,
            String reason,
            int turnsPlayed,
            String p1TeamJson,
            String p2TeamJson,
            String eventsJson,
            Instant completedAt
    ) {
        this.id = id;
        this.battleId = battleId;
        this.mode = mode;
        this.format = format;
        this.winnerSide = winnerSide;
        this.reason = reason;
        this.turnsPlayed = turnsPlayed;
        this.p1TeamJson = p1TeamJson;
        this.p2TeamJson = p2TeamJson;
        this.eventsJson = eventsJson;
        this.completedAt = completedAt;
    }

    public String getId() {
        return id;
    }

    public String getBattleId() {
        return battleId;
    }

    public String getMode() {
        return mode;
    }

    public String getFormat() {
        return format;
    }

    public String getWinnerSide() {
        return winnerSide;
    }

    public String getReason() {
        return reason;
    }

    public int getTurnsPlayed() {
        return turnsPlayed;
    }

    public String getP1TeamJson() {
        return p1TeamJson;
    }

    public String getP2TeamJson() {
        return p2TeamJson;
    }

    public String getEventsJson() {
        return eventsJson;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
