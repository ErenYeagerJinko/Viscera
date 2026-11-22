package com.viscera.snapshot;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Serialized settings snapshot representing player preferences per GDD §8.6 and plan.md §2.3.1.
 */
public class SettingsSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 2001L;

    private int volume = 80;
    private Map<String, String> keyBindings;
    private boolean colorblindPalette = false;
    private boolean reducedMotion = false;

    /**
     * Default constructor for serialization.
     */
    public SettingsSnapshot() {
        this.keyBindings = new HashMap<>();
    }

    /**
     * Constructs a SettingsSnapshot with explicit parameters.
     *
     * @param volume             master audio volume (0-100)
     * @param keyBindings        custom keybinding action map
     * @param colorblindPalette  high-contrast colorblind toggle
     * @param reducedMotion      motion reduction toggle
     */
    public SettingsSnapshot(int volume, Map<String, String> keyBindings, boolean colorblindPalette, boolean reducedMotion) {
        this.volume = volume;
        this.keyBindings = (keyBindings != null) ? new HashMap<>(keyBindings) : new HashMap<>();
        this.colorblindPalette = colorblindPalette;
        this.reducedMotion = reducedMotion;
    }

    public int getVolume() {
        return volume;
    }

    public void setVolume(int volume) {
        this.volume = volume;
    }

    public Map<String, String> getKeyBindings() {
        return keyBindings;
    }

    public void setKeyBindings(Map<String, String> keyBindings) {
        this.keyBindings = (keyBindings != null) ? new HashMap<>(keyBindings) : new HashMap<>();
    }

    public boolean isColorblindPalette() {
        return colorblindPalette;
    }

    public void setColorblindPalette(boolean colorblindPalette) {
        this.colorblindPalette = colorblindPalette;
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
        SettingsSnapshot that = (SettingsSnapshot) o;
        return volume == that.volume &&
                colorblindPalette == that.colorblindPalette &&
                reducedMotion == that.reducedMotion &&
                Objects.equals(keyBindings, that.keyBindings);
    }

    @Override
    public int hashCode() {
        return Objects.hash(volume, keyBindings, colorblindPalette, reducedMotion);
    }

    @Override
    public String toString() {
        return "SettingsSnapshot{" +
                "volume=" + volume +
                ", keyBindings=" + keyBindings +
                ", colorblindPalette=" + colorblindPalette +
                ", reducedMotion=" + reducedMotion +
                '}';
    }
}
