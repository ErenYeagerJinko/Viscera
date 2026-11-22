package com.viscera.client.ui.input;

import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyBindingConfigTest {

    @Test
    void defaultsMatchTheGdd() {
        KeyBindingConfig config = KeyBindingConfig.defaults();

        assertEquals(Optional.of(GameAction.MOVE_UP), config.actionFor(KeyCode.W));
        assertEquals(Optional.of(GameAction.MOVE_UP), config.actionFor(KeyCode.UP));
        assertEquals(Optional.of(GameAction.SKIP), config.actionFor(KeyCode.SPACE));
        assertEquals(Optional.of(GameAction.ATTACK), config.actionFor(KeyCode.F));
        assertEquals(Optional.of(GameAction.ABILITY), config.actionFor(KeyCode.E));
        assertEquals(Optional.of(GameAction.EJECT), config.actionFor(KeyCode.Q));
        assertEquals(Optional.of(GameAction.RECALL), config.actionFor(KeyCode.R));
        assertTrue(config.actionFor(KeyCode.Z).isEmpty());
    }

    @Test
    void rebindToFreeKey() {
        KeyBindingConfig config = KeyBindingConfig.defaults();

        Optional<GameAction> displaced = config.rebind(GameAction.ATTACK, 0, KeyCode.J);

        assertTrue(displaced.isEmpty());
        assertEquals(Optional.of(GameAction.ATTACK), config.actionFor(KeyCode.J));
        assertTrue(config.actionFor(KeyCode.F).isEmpty());
    }

    @Test
    void rebindToUsedKeySwapsSoNothingIsLost() {
        KeyBindingConfig config = KeyBindingConfig.defaults();

        Optional<GameAction> displaced = config.rebind(GameAction.ATTACK, 0, KeyCode.E);

        assertEquals(Optional.of(GameAction.ABILITY), displaced);
        assertEquals(Optional.of(GameAction.ATTACK), config.actionFor(KeyCode.E));
        assertEquals(Optional.of(GameAction.ABILITY), config.actionFor(KeyCode.F));
    }

    @Test
    void secondSlotCanBeAdded() {
        KeyBindingConfig config = KeyBindingConfig.defaults();

        config.rebind(GameAction.SKIP, 1, KeyCode.ENTER);

        assertEquals(List.of(KeyCode.SPACE, KeyCode.ENTER), config.keysFor(GameAction.SKIP));
    }

    @Test
    void bindingOwnSecondKeyToFirstSlotSwapsSlots() {
        KeyBindingConfig config = KeyBindingConfig.defaults();

        config.rebind(GameAction.MOVE_UP, 0, KeyCode.UP);

        assertEquals(List.of(KeyCode.UP, KeyCode.W), config.keysFor(GameAction.MOVE_UP));
    }

    @Test
    void bindingOwnOnlyKeyToSecondSlotIsHarmless() {
        KeyBindingConfig config = KeyBindingConfig.defaults();

        config.rebind(GameAction.RECALL, 1, KeyCode.R);

        assertEquals(List.of(KeyCode.R), config.keysFor(GameAction.RECALL));
    }

    @Test
    void reservedKeysAndBadSlotsAreRejected() {
        KeyBindingConfig config = KeyBindingConfig.defaults();

        assertThrows(IllegalArgumentException.class, () -> config.rebind(GameAction.SKIP, 0, KeyCode.ESCAPE));
        assertThrows(IllegalArgumentException.class, () -> config.rebind(GameAction.SKIP, 2, KeyCode.K));
    }

    @Test
    void mapRoundTrip() {
        KeyBindingConfig config = KeyBindingConfig.defaults();
        config.rebind(GameAction.ATTACK, 0, KeyCode.J);

        Map<String, String> saved = config.toMap();
        KeyBindingConfig loaded = KeyBindingConfig.fromMap(saved);

        assertEquals("W,UP", saved.get("MOVE_UP"));
        assertEquals(saved, loaded.toMap());
    }

    @Test
    void fromMapSkipsBadEntriesAndFillsDefaults() {
        Map<String, String> saved = new HashMap<>();
        saved.put("ATTACK", "nonsense,ESCAPE");
        saved.put("ABILITY", "e");
        saved.put("RECALL", "E");
        saved.put("FLY", "X");

        KeyBindingConfig loaded = KeyBindingConfig.fromMap(saved);

        assertEquals(List.of(KeyCode.F), loaded.keysFor(GameAction.ATTACK), "bad keys fall back to default");
        assertEquals(List.of(KeyCode.E), loaded.keysFor(GameAction.ABILITY), "key names ignore case");
        assertEquals(List.of(KeyCode.R), loaded.keysFor(GameAction.RECALL), "E is taken, so default R is used");
        for (GameAction action : GameAction.values()) {
            assertFalse(loaded.keysFor(action).isEmpty(), action + " should still have a key");
        }
    }

    @Test
    void nullMapGivesDefaults() {
        assertEquals(KeyBindingConfig.defaults().toMap(), KeyBindingConfig.fromMap(null).toMap());
    }

    @Test
    void describeShowsKeyNames() {
        assertEquals("W / Up", KeyBindingConfig.defaults().describe(GameAction.MOVE_UP));
    }

    @Test
    void survivesJavaSerialization() throws Exception {
        KeyBindingConfig config = KeyBindingConfig.defaults();
        config.rebind(GameAction.EJECT, 0, KeyCode.X);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(config);
        }
        KeyBindingConfig copy;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            copy = (KeyBindingConfig) in.readObject();
        }

        assertEquals(config.toMap(), copy.toMap());
    }
}
