package com.viscera.client.ui.input;

import javafx.scene.input.KeyCode;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Which keys trigger which {@link GameAction}. Every action has a primary key
 * and may have a second one (the arrow keys are the second move keys).
 *
 * <p>Bindings are saved per profile as a map of action name to key names,
 * for example {@code MOVE_UP -> "W,UP"}. Escape is reserved for the pause
 * menu and can't be bound.</p>
 */
public class KeyBindingConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Keys that can never be bound because the screens use them. */
    public static final Set<KeyCode> RESERVED = Set.of(KeyCode.ESCAPE, KeyCode.TAB);

    private static final String SEPARATOR = ",";

    /** The keys bound to each action, primary first. */
    private final EnumMap<GameAction, List<KeyCode>> bindings = new EnumMap<>(GameAction.class);

    /**
     * Creates a config with the default keys from the GDD.
     */
    public KeyBindingConfig() {
        resetToDefaults();
    }

    /**
     * The default bindings: WASD and arrows to move, Space to skip, F attack,
     * E ability, Q eject, R recall.
     *
     * @return a new config with the defaults
     */
    public static KeyBindingConfig defaults() {
        return new KeyBindingConfig();
    }

    /**
     * Puts every action back on its default keys.
     */
    public final void resetToDefaults() {
        bindings.clear();
        bindings.put(GameAction.MOVE_UP, keys(KeyCode.W, KeyCode.UP));
        bindings.put(GameAction.MOVE_DOWN, keys(KeyCode.S, KeyCode.DOWN));
        bindings.put(GameAction.MOVE_LEFT, keys(KeyCode.A, KeyCode.LEFT));
        bindings.put(GameAction.MOVE_RIGHT, keys(KeyCode.D, KeyCode.RIGHT));
        bindings.put(GameAction.SKIP, keys(KeyCode.SPACE));
        bindings.put(GameAction.ATTACK, keys(KeyCode.F));
        bindings.put(GameAction.ABILITY, keys(KeyCode.E));
        bindings.put(GameAction.EJECT, keys(KeyCode.Q));
        bindings.put(GameAction.RECALL, keys(KeyCode.R));
    }

    /**
     * Replaces every binding with a copy of another config's bindings. Anyone
     * holding this object sees the change straight away.
     *
     * @param other bindings to copy
     */
    public void copyFrom(KeyBindingConfig other) {
        bindings.clear();
        other.bindings.forEach((action, keys) -> bindings.put(action, new ArrayList<>(keys)));
    }

    /**
     * Finds the action bound to a key.
     *
     * @param key the pressed key
     * @return the action, or empty if the key isn't bound
     */
    public Optional<GameAction> actionFor(KeyCode key) {
        for (Map.Entry<GameAction, List<KeyCode>> entry : bindings.entrySet()) {
            if (entry.getValue().contains(key)) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    /**
     * The keys bound to an action, primary first.
     *
     * @param action the action
     * @return the keys, possibly empty
     */
    public List<KeyCode> keysFor(GameAction action) {
        return Collections.unmodifiableList(bindings.getOrDefault(action, List.of()));
    }

    /**
     * Binds a key to an action, replacing the primary key (slot 0) or the
     * second key (slot 1). If another action already uses the key, that
     * action gets this action's old key instead, so no binding is lost.
     *
     * @param action the action to change
     * @param slot   0 for the primary key, 1 for the second key
     * @param key    the new key
     * @return the action that had to give up the key, or empty if there was none
     * @throws IllegalArgumentException if the key is reserved or the slot isn't 0 or 1
     */
    public Optional<GameAction> rebind(GameAction action, int slot, KeyCode key) {
        if (RESERVED.contains(key)) {
            throw new IllegalArgumentException(key.getName() + " is reserved and can't be bound.");
        }
        if (slot != 0 && slot != 1) {
            throw new IllegalArgumentException("Slot must be 0 or 1.");
        }
        List<KeyCode> mine = bindings.computeIfAbsent(action, a -> new ArrayList<>());
        KeyCode old = slot < mine.size() ? mine.get(slot) : null;
        if (key == old) {
            return Optional.empty();
        }

        Optional<GameAction> previousOwner = actionFor(key);
        if (previousOwner.isPresent() && previousOwner.get() == action) {
            // the key is already this action's other slot: just swap the two slots
            if (mine.size() == 2) {
                Collections.swap(mine, 0, 1);
            }
            return Optional.empty();
        }
        previousOwner.ifPresent(other -> {
            List<KeyCode> theirs = bindings.get(other);
            int index = theirs.indexOf(key);
            if (old != null) {
                theirs.set(index, old);
            } else {
                theirs.remove(index);
            }
        });

        if (slot < mine.size()) {
            mine.set(slot, key);
        } else {
            mine.add(key);
        }
        return previousOwner;
    }

    /**
     * Writes the bindings in the format saved with the profile settings.
     *
     * @return action name to comma-separated key names, for example {@code MOVE_UP -> "W,UP"}
     */
    public Map<String, String> toMap() {
        Map<String, String> result = new LinkedHashMap<>();
        for (GameAction action : GameAction.values()) {
            List<String> names = new ArrayList<>();
            for (KeyCode key : keysFor(action)) {
                names.add(key.name());
            }
            result.put(action.name(), String.join(SEPARATOR, names));
        }
        return result;
    }

    /**
     * Reads bindings saved with {@link #toMap()}. Unknown actions, unknown or
     * reserved keys, and keys used twice are skipped; any action left without
     * a key falls back to its default, so the game is always playable.
     *
     * @param saved the saved map, may be {@code null}
     * @return the config
     */
    public static KeyBindingConfig fromMap(Map<String, String> saved) {
        KeyBindingConfig defaults = defaults();
        KeyBindingConfig config = new KeyBindingConfig();
        if (saved == null) {
            return config;
        }
        config.bindings.clear();
        java.util.Set<KeyCode> used = java.util.EnumSet.noneOf(KeyCode.class);
        for (GameAction action : GameAction.values()) {
            List<KeyCode> keys = new ArrayList<>();
            String value = saved.get(action.name());
            if (value != null) {
                for (String part : value.split(SEPARATOR)) {
                    parseKey(part).filter(k -> !RESERVED.contains(k) && !used.contains(k)).ifPresent(k -> {
                        if (keys.size() < 2) {
                            keys.add(k);
                            used.add(k);
                        }
                    });
                }
            }
            config.bindings.put(action, keys);
        }
        // give actions with no keys their defaults, if those keys are still free
        for (GameAction action : GameAction.values()) {
            List<KeyCode> keys = config.bindings.get(action);
            if (keys.isEmpty()) {
                for (KeyCode k : defaults.keysFor(action)) {
                    if (!used.contains(k)) {
                        keys.add(k);
                        used.add(k);
                    }
                }
            }
        }
        return config;
    }

    /**
     * Text for showing an action's keys, for example "W / Up".
     *
     * @param action the action
     * @return the key names, or "Unbound"
     */
    public String describe(GameAction action) {
        List<String> names = new ArrayList<>();
        for (KeyCode key : keysFor(action)) {
            names.add(key.getName());
        }
        return names.isEmpty() ? "Unbound" : String.join(" / ", names);
    }

    private static Optional<KeyCode> parseKey(String name) {
        try {
            return Optional.of(KeyCode.valueOf(name.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static List<KeyCode> keys(KeyCode... keys) {
        return new ArrayList<>(List.of(keys));
    }
}
