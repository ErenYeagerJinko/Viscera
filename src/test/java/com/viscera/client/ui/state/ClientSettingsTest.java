package com.viscera.client.ui.state;

import com.viscera.client.ui.input.GameAction;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientSettingsTest {

    @Test
    void defaults() {
        ClientSettings s = new ClientSettings();

        assertEquals(ClientSettings.DEFAULT_VOLUME, s.masterVolume());
        assertFalse(s.reducedMotion());
        assertFalse(s.highContrast());
        assertTrue(s.showTutorialTips());
        assertEquals(List.of(KeyCode.F), s.keys().keysFor(GameAction.ATTACK));
    }

    @Test
    void volumesAreClamped() {
        ClientSettings s = new ClientSettings();

        s.setMasterVolume(1.7);
        s.setSfxVolume(-0.2);

        assertEquals(1.0, s.masterVolume());
        assertEquals(0.0, s.sfxVolume());
    }

    @Test
    void exportImportRoundTrip() throws Exception {
        ClientSettings s = new ClientSettings();
        s.setMasterVolume(0.25);
        s.setReducedMotion(true);
        s.setHighContrast(true);
        s.setIsometricView(true);
        s.keys().rebind(GameAction.ATTACK, 0, KeyCode.J);
        StringWriter file = new StringWriter();

        s.export(file);
        ClientSettings.ImportResult result = ClientSettings.importFrom(new StringReader(file.toString()));

        assertTrue(result.warnings().isEmpty(), result.warnings().toString());
        assertEquals(0.25, result.settings().masterVolume());
        assertTrue(result.settings().reducedMotion());
        assertTrue(result.settings().highContrast());
        assertTrue(result.settings().isometricView());
        assertEquals(List.of(KeyCode.J), result.settings().keys().keysFor(GameAction.ATTACK));
    }

    @Test
    void badValuesFallBackWithWarnings() throws Exception {
        String file = """
                audio.master=loud
                audio.effects=3
                access.reducedMotion=maybe
                key.ATTACK=ESCAPE
                """;

        ClientSettings.ImportResult result = ClientSettings.importFrom(new StringReader(file));

        assertEquals(ClientSettings.DEFAULT_VOLUME, result.settings().masterVolume());
        assertEquals(ClientSettings.DEFAULT_VOLUME, result.settings().sfxVolume());
        assertFalse(result.settings().reducedMotion());
        assertEquals(List.of(KeyCode.F), result.settings().keys().keysFor(GameAction.ATTACK));
        assertEquals(4, result.warnings().size(), result.warnings().toString());
    }

    @Test
    void partialFileWithValidKeysHasNoWarnings() throws Exception {
        ClientSettings.ImportResult result = ClientSettings.importFrom(new StringReader("key.ATTACK=j\n"));

        assertTrue(result.warnings().isEmpty(), result.warnings().toString());
        assertEquals(List.of(KeyCode.J), result.settings().keys().keysFor(GameAction.ATTACK));
        assertEquals(List.of(KeyCode.R), result.settings().keys().keysFor(GameAction.RECALL));
    }

    @Test
    void copyFromKeepsTheSameKeyObject() {
        ClientSettings live = new ClientSettings();
        var keysUsedByTheGame = live.keys();
        ClientSettings imported = new ClientSettings();
        imported.keys().rebind(GameAction.SKIP, 0, KeyCode.K);

        live.copyFrom(imported);

        assertTrue(keysUsedByTheGame == live.keys(), "the game's input mapper must see imported keys");
        assertEquals(List.of(KeyCode.K), keysUsedByTheGame.keysFor(GameAction.SKIP));
    }

    @Test
    void emptyFileGivesDefaultsWithoutWarnings() throws Exception {
        ClientSettings.ImportResult result = ClientSettings.importFrom(new StringReader(""));

        assertTrue(result.warnings().isEmpty());
        assertEquals(ClientSettings.DEFAULT_VOLUME, result.settings().masterVolume());
    }

    @Test
    void copyFromAndReset() {
        ClientSettings imported = new ClientSettings();
        imported.setHighContrast(true);
        imported.keys().rebind(GameAction.RECALL, 0, KeyCode.T);
        ClientSettings live = new ClientSettings();

        live.copyFrom(imported);
        assertTrue(live.highContrast());
        assertEquals(List.of(KeyCode.T), live.keys().keysFor(GameAction.RECALL));

        live.resetToDefaults();
        assertFalse(live.highContrast());
        assertEquals(List.of(KeyCode.R), live.keys().keysFor(GameAction.RECALL));
    }
}
