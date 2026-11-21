package com.viscera.orm.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * JPA entity representing a player profile per GDD §8.6 and plan.md §2.2.1.
 *
 * <p>Maps to the {@code player} table and manages lifecycle cascades to
 * player settings and game run history.</p>
 */
@Entity
@Table(name = "player")
public class PlayerEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "player_id", nullable = false, length = 64)
    private String playerId;

    @Column(name = "username", nullable = false, unique = true, length = 64)
    private String username;

    @Column(name = "created_at", nullable = false, length = 64)
    private String createdAt;

    @OneToOne(mappedBy = "player", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private SettingEntity settings;

    @OneToMany(mappedBy = "player", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GameRunEntity> runs = new ArrayList<>();

    /**
     * Default constructor required by JPA specification.
     */
    public PlayerEntity() {
    }

    /**
     * Convenience constructor to initialize a new player profile.
     *
     * @param playerId unique player identifier (UUID)
     * @param username unique display name
     * @param createdAt ISO-8601 creation timestamp string
     */
    public PlayerEntity(String playerId, String username, String createdAt) {
        this.playerId = playerId;
        this.username = username;
        this.createdAt = createdAt;
    }

    public String getPlayerId() {
        return playerId;
    }

    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public SettingEntity getSettings() {
        return settings;
    }

    public void setSettings(SettingEntity settings) {
        this.settings = settings;
        if (settings != null) {
            settings.setPlayer(this);
        }
    }

    public List<GameRunEntity> getRuns() {
        return runs;
    }

    public void setRuns(List<GameRunEntity> runs) {
        this.runs = runs != null ? runs : new ArrayList<>();
    }

    public void addRun(GameRunEntity run) {
        if (run != null) {
            runs.add(run);
        }
    }

    public void removeRun(GameRunEntity run) {
        if (run != null) {
            runs.remove(run);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PlayerEntity that = (PlayerEntity) o;
        return Objects.equals(playerId, that.playerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerId);
    }

    @Override
    public String toString() {
        return "PlayerEntity{" +
                "playerId='" + playerId + '\'' +
                ", username='" + username + '\'' +
                ", createdAt='" + createdAt + '\'' +
                '}';
    }
}
