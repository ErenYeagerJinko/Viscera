package com.viscera.api.dto;

import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object representing player profile details returned by API endpoints.
 */
public class ProfileDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private String playerId;
    private String username;
    private String createdAt;
    private int volume = 80;
    private String keyBindingsJson = "{}";
    private boolean colorblindMode = false;
    private boolean reducedMotion = false;
    private boolean hasSavedRun = false; // filled in by the API so the client knows when to offer Resume

    public ProfileDto() {
    }

    public ProfileDto(String playerId, String username, String createdAt) {
        this.playerId = playerId;
        this.username = username;
        this.createdAt = createdAt;
    }

    public ProfileDto(String playerId, String username, String createdAt, int volume,
                      String keyBindingsJson, boolean colorblindMode, boolean reducedMotion) {
        this.playerId = playerId;
        this.username = username;
        this.createdAt = createdAt;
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

    /**
     * Whether this profile has a saved run waiting to be resumed.
     *
     * @return true when a saved run exists
     */
    public boolean isHasSavedRun() {
        return hasSavedRun;
    }

    /**
     * Sets whether this profile has a saved run waiting to be resumed.
     *
     * @param hasSavedRun true when a saved run exists
     */
    public void setHasSavedRun(boolean hasSavedRun) {
        this.hasSavedRun = hasSavedRun;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ProfileDto that = (ProfileDto) o;
        return Objects.equals(playerId, that.playerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerId);
    }

    @Override
    public String toString() {
        return "ProfileDto{" +
                "playerId='" + playerId + '\'' +
                ", username='" + username + '\'' +
                ", createdAt='" + createdAt + '\'' +
                '}';
    }
}
