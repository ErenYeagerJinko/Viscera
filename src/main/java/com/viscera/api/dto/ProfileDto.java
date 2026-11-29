package com.viscera.api.dto;

import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object representing player profile details returned by API endpoints.
 */
public class ProfileDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The profile's id. */
    private String playerId;
    /** The player's name. */
    private String username;
    /** When it was created, as ISO-8601 text. */
    private String createdAt;
    /** Master volume, 0 to 100. */
    private int volume = 80;
    /** The key bindings as JSON. */
    private String keyBindingsJson = "{}";
    /** Whether colour-blind glyphs are on. */
    private boolean colorblindMode = false;
    /** Whether reduced motion is on. */
    private boolean reducedMotion = false;
    /** Whether the profile has a saved run to resume. */
    private boolean hasSavedRun = false; // filled in by the API so the client knows when to offer Resume
    /** Highest floor unlocked for starting hosts (1-based). */
    private int highestFloor = 1;

    /**
     * Creates an empty ProfileDto, for JSON.
     */
    public ProfileDto() {
    }

    /**
     * Creates a ProfileDto.
     *
     * @param playerId the profile's id
     * @param username the player's name
     * @param createdAt when it was created, as ISO-8601 text
     */
    public ProfileDto(String playerId, String username, String createdAt) {
        this.playerId = playerId;
        this.username = username;
        this.createdAt = createdAt;
    }

    /**
     * Creates a ProfileDto.
     *
     * @param playerId the profile's id
     * @param username the player's name
     * @param createdAt when it was created, as ISO-8601 text
     * @param volume master volume, 0 to 100
     * @param keyBindingsJson the key bindings as JSON
     * @param colorblindMode whether colour-blind glyphs are on
     * @param reducedMotion whether reduced motion is on
     */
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

    /**
     * The profile's id.
     *
     * @return the profile's id
     */
    public String getPlayerId() {
        return playerId;
    }

    /**
     * Sets the profile's id.
     *
     * @param playerId the profile's id
     */
    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    /**
     * The player's name.
     *
     * @return the player's name
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the player's name.
     *
     * @param username the player's name
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * When it was created, as ISO-8601 text.
     *
     * @return when it was created, as ISO-8601 text
     */
    public String getCreatedAt() {
        return createdAt;
    }

    /**
     * Sets when it was created, as ISO-8601 text.
     *
     * @param createdAt when it was created, as ISO-8601 text
     */
    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Master volume, 0 to 100.
     *
     * @return master volume, 0 to 100
     */
    public int getVolume() {
        return volume;
    }

    /**
     * Sets master volume, 0 to 100.
     *
     * @param volume master volume, 0 to 100
     */
    public void setVolume(int volume) {
        this.volume = volume;
    }

    /**
     * The key bindings as JSON.
     *
     * @return the key bindings as JSON
     */
    public String getKeyBindingsJson() {
        return keyBindingsJson;
    }

    /**
     * Sets the key bindings as JSON.
     *
     * @param keyBindingsJson the key bindings as JSON
     */
    public void setKeyBindingsJson(String keyBindingsJson) {
        this.keyBindingsJson = keyBindingsJson != null ? keyBindingsJson : "{}";
    }

    /**
     * Whether colour-blind glyphs are on.
     *
     * @return whether colour-blind glyphs are on
     */
    public boolean isColorblindMode() {
        return colorblindMode;
    }

    /**
     * Sets whether colour-blind glyphs are on.
     *
     * @param colorblindMode whether colour-blind glyphs are on
     */
    public void setColorblindMode(boolean colorblindMode) {
        this.colorblindMode = colorblindMode;
    }

    /**
     * Whether reduced motion is on.
     *
     * @return whether reduced motion is on
     */
    public boolean isReducedMotion() {
        return reducedMotion;
    }

    /**
     * Sets whether reduced motion is on.
     *
     * @param reducedMotion whether reduced motion is on
     */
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

    /** Highest floor unlocked on this profile (1-based). */
    public int getHighestFloor() {
        return highestFloor;
    }

    /** Sets the highest floor unlocked on this profile (1-based). */
    public void setHighestFloor(int highestFloor) {
        this.highestFloor = Math.max(1, highestFloor);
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
