package com.viscera.client.ui.state;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Balance values the admin can change, each with an allowed range. Defaults
 * are the GDD values. Kept on the client until the admin screen is connected
 * to the server.
 */
public final class ContentValues {

    /**
     * One editable value.
     *
     * @param key          key used when saving, for example {@code guard.hp}
     * @param label        name shown to the admin
     * @param min          smallest allowed value
     * @param max          largest allowed value
     * @param defaultValue GDD default
     */
    public record Entry(String key, String label, int min, int max, int defaultValue) {
    }

    private static final List<Entry> ENTRIES = List.of(
            new Entry("guard.hp", "Guard life", 1, 100, 30),
            new Entry("guard.drain", "Guard drain per turn", 0, 10, 1),
            new Entry("bat.hp", "Bat life", 1, 100, 18),
            new Entry("bat.drain", "Bat drain per turn", 0, 10, 2),
            new Entry("scout.hp", "Scout life", 1, 100, 15),
            new Entry("scout.drain", "Scout drain per turn", 0, 10, 1),
            new Entry("scout.attackRange", "Scout attack range", 1, 6, 3),
            new Entry("medic.hp", "Medic life", 1, 100, 20),
            new Entry("medic.drain", "Medic drain per turn", 0, 10, 2),
            new Entry("medic.mendCooldown", "Mend cooldown (moves)", 1, 20, 6),
            new Entry("warden.hp", "Warden life", 10, 300, 60),
            new Entry("trust.perLie", "Trust lost per lie", 0, 50, 10),
            new Entry("trust.perPossession", "Trust gained per possession", 0, 50, 20),
            new Entry("recall.perFloor", "Recalls per floor", 0, 5, 2),
            new Entry("hostless.turns", "Hostless turns", 1, 20, 5));

    private static final ContentValues SHARED = new ContentValues();

    private final Map<String, Integer> values = new LinkedHashMap<>();

    /**
     * Creates the values with their defaults.
     */
    public ContentValues() {
        resetToDefaults();
    }

    /**
     * The values shared by the admin screen while the game runs.
     *
     * @return the shared values
     */
    public static ContentValues shared() {
        return SHARED;
    }

    /**
     * Every editable value, in display order.
     *
     * @return the entries
     */
    public static List<Entry> entries() {
        return ENTRIES;
    }

    /**
     * The current value of a key.
     *
     * @param key one of the entry keys
     * @return the value
     */
    public int get(String key) {
        Integer v = values.get(key);
        if (v == null) {
            throw new IllegalArgumentException("Unknown content key " + key);
        }
        return v;
    }

    /**
     * Puts every value back to its GDD default.
     */
    public void resetToDefaults() {
        for (Entry e : ENTRIES) {
            values.put(e.key(), e.defaultValue());
        }
    }

    /**
     * Checks typed values and saves them only if every one is valid.
     *
     * @param typed key to the text typed in its field; keys left out keep their value
     * @return key to error message; empty means everything was saved
     */
    public Map<String, String> update(Map<String, String> typed) {
        Map<String, String> errors = new LinkedHashMap<>();
        Map<String, Integer> parsed = new LinkedHashMap<>();
        for (Map.Entry<String, String> field : typed.entrySet()) {
            Entry entry = find(field.getKey());
            if (entry == null) {
                errors.put(field.getKey(), "Unknown setting.");
                continue;
            }
            String text = field.getValue() == null ? "" : field.getValue().trim();
            try {
                int v = Integer.parseInt(text);
                if (v < entry.min() || v > entry.max()) {
                    errors.put(entry.key(), entry.label() + " must be between " + entry.min() + " and "
                            + entry.max() + ".");
                } else {
                    parsed.put(entry.key(), v);
                }
            } catch (NumberFormatException e) {
                errors.put(entry.key(), entry.label() + " must be a whole number.");
            }
        }
        if (errors.isEmpty()) {
            values.putAll(parsed);
        }
        return errors;
    }

    private static Entry find(String key) {
        for (Entry e : ENTRIES) {
            if (e.key().equals(key)) {
                return e;
            }
        }
        return null;
    }
}
