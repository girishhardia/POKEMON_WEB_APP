package com.pokesim.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "saved_teams")
public class SavedTeamEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(length = 100, nullable = false)
    private String name;

    @Column(length = 16, nullable = false)
    private String format;

    @Column(name = "slots_json", columnDefinition = "TEXT", nullable = false)
    private String slotsJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SavedTeamEntity() {
    }

    public SavedTeamEntity(String id, String name, String format, String slotsJson, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.name = name;
        this.format = format;
        this.slotsJson = slotsJson;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getSlotsJson() {
        return slotsJson;
    }

    public void setSlotsJson(String slotsJson) {
        this.slotsJson = slotsJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
