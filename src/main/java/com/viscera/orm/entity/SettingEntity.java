package com.viscera.orm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

/**
 * JPA entity representing player preferences and audio/input configurations per GDD §8.6 and plan.md §2.2.1.
 *
 * <p>Maps to the {@code setting} table with a shared primary key constraint
 * linking directly to the associated {@link PlayerEntity}.</p>
 */
@Entity
@Table(name = "setting")
public class SettingEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "player_id", nullable = false, length = 64)
    private String playerId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "player_id")
    private PlayerEntity player;

    @Column(name = "volume", nullable = false)
    private int volume = 80;

    @Column(name = "key_bindings_json", nullable = false, length = 2048)
    private String keyBindingsJson = "{}";

    @Column(name = "colorblind_mode", nullable = false)
    private boolean colorblindMode = false;

    @Column(name = "reduced_motion", nullable = false)
    private boolean reducedMotion = false;

    /**
     * Default constructor required by JPA specification.
     */
    public SettingEntity() {
    }

    /**
     * Constructs a SettingEntity bound to a player with default settings.
     *
     * @param player parent player profile
     */
    public SettingEntity(PlayerEntity player) {
        this.player = player;
        if (player != null) {
            this.playerId = player.getPlayerId();
        }
    }

    /**
     * Constructs a fully initialized SettingEntity.
     *
     * @param playerId player identifier
     * @param volume master audio volume [0-100]
     * @param keyBindingsJson JSON string of custom key bindings
     * @param colorblindMode high contrast palette enabled flag
     * @param reducedMotion screen shake and motion reduction flag
     */
    public SettingEntity(String playerId, int volume, String keyBindingsJson, boolean colorblindMode, boolean reducedMotion) {
        this.playerId = playerId;
        this.volume = volume;
        this.keyBindingsJson = keyBindingsJson != null ? keyBindingsJson : "{}";
        this.colorblindMode = colorblindMode;
        this.reducedMotion = reducedMotion;
    }

    public String getPlayerId() {
        return playerId;
    }

    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public PlayerEntity getPlayer() {
        return player;
    }

    public void setPlayer(PlayerEntity player) {
        this.player = player;
        if (player != null) {
            this.playerId = player.getPlayerId();
        }
    }

    public int getVolume() {
        return volume;
    }

    public void setVolume(int volume) {
        this.volume = volume;
    }

    public String getKeyBindingsJson() {
        return keyBindingsJson;
    }

    public void setKeyBindingsJson(String keyBindingsJson) {
        this.keyBindingsJson = keyBindingsJson != null ? keyBindingsJson : "{}";
    }

    public boolean isColorblindMode() {
        return colorblindMode;
    }

    public void setColorblindMode(boolean colorblindMode) {
        this.colorblindMode = colorblindMode;
    }

    public boolean isReducedMotion() {
        return reducedMotion;
    }

    public void setReducedMotion(boolean reducedMotion) {
        this.reducedMotion = reducedMotion;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SettingEntity that = (SettingEntity) o;
        return Objects.equals(playerId, that.playerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerId);
    }

    @Override
    public String toString() {
        return "SettingEntity{" +
                "playerId='" + playerId + '\'' +
                ", volume=" + volume +
                ", keyBindingsJson='" + keyBindingsJson + '\'' +
                ", colorblindMode=" + colorblindMode +
                ", reducedMotion=" + reducedMotion +
                '}';
    }
}
