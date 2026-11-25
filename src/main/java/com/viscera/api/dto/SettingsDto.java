package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object representing player preferences and settings per GDD §8.6 and plan.md §2.4.2.
 */
public class SettingsDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Master volume, 0 to 100. */
    private int volume = 80;
    /** The key bindings as JSON. */
    private String keyBindingsJson = "{}";
    /** Whether colour-blind glyphs are on. */
    private boolean colorblindMode = false;
    /** Whether reduced motion is on. */
    private boolean reducedMotion = false;

    /**
     * Creates an empty SettingsDto, for JSON.
     */
    public SettingsDto() {
    }

    /**
     * Creates a SettingsDto.
     *
     * @param volume master volume, 0 to 100
     * @param keyBindingsJson the key bindings as JSON
     * @param colorblindMode whether colour-blind glyphs are on
     * @param reducedMotion whether reduced motion is on
     */
    public SettingsDto(int volume, String keyBindingsJson, boolean colorblindMode, boolean reducedMotion) {
        this.volume = volume;
        this.keyBindingsJson = (keyBindingsJson != null && !keyBindingsJson.trim().isEmpty()) ? keyBindingsJson : "{}";
        this.colorblindMode = colorblindMode;
        this.reducedMotion = reducedMotion;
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
        this.keyBindingsJson = (keyBindingsJson != null && !keyBindingsJson.trim().isEmpty()) ? keyBindingsJson : "{}";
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SettingsDto that = (SettingsDto) o;
        return volume == that.volume &&
                colorblindMode == that.colorblindMode &&
                reducedMotion == that.reducedMotion &&
                Objects.equals(keyBindingsJson, that.keyBindingsJson);
    }

    @Override
    public int hashCode() {
        return Objects.hash(volume, keyBindingsJson, colorblindMode, reducedMotion);
    }

    @Override
    public String toString() {
        return "SettingsDto{" +
                "volume=" + volume +
                ", keyBindingsJson='" + keyBindingsJson + '\'' +
                ", colorblindMode=" + colorblindMode +
                ", reducedMotion=" + reducedMotion +
                '}';
    }
}
