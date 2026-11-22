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

    private int volume = 80;
    private String keyBindingsJson = "{}";
    private boolean colorblindMode = false;
    private boolean reducedMotion = false;

    public SettingsDto() {
    }

    public SettingsDto(int volume, String keyBindingsJson, boolean colorblindMode, boolean reducedMotion) {
        this.volume = volume;
        this.keyBindingsJson = (keyBindingsJson != null && !keyBindingsJson.trim().isEmpty()) ? keyBindingsJson : "{}";
        this.colorblindMode = colorblindMode;
        this.reducedMotion = reducedMotion;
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
        this.keyBindingsJson = (keyBindingsJson != null && !keyBindingsJson.trim().isEmpty()) ? keyBindingsJson : "{}";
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
