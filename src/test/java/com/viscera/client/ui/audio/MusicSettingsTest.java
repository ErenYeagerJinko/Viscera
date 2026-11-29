package com.viscera.client.ui.audio;

import com.viscera.client.ui.state.ClientSettings;
import java.io.StringReader;
import java.io.StringWriter;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MusicSettingsTest {
    @Test void musicSurvivesExportImportAndCopy() throws Exception {
        ClientSettings original = new ClientSettings();
        original.setMusicVolume(0.23);
        original.setSfxVolume(0.67);
        StringWriter text = new StringWriter();
        original.export(text);
        ClientSettings restored = ClientSettings.importFrom(new StringReader(text.toString())).settings();
        ClientSettings target = new ClientSettings();
        target.copyFrom(restored);
        assertEquals(0.23, target.musicVolume());
        assertEquals(0.67, target.sfxVolume());
    }

    @Test void invalidMusicVolumeUsesSettingsValidation() throws Exception {
        var result = ClientSettings.importFrom(new StringReader("audio.music=bad"));
        assertFalse(result.warnings().isEmpty());
        assertEquals(new ClientSettings().musicVolume(), result.settings().musicVolume());
        result.settings().setMusicVolume(2);
        assertEquals(1, result.settings().musicVolume());
        result.settings().setMusicVolume(-1);
        assertEquals(0, result.settings().musicVolume());
        result.settings().resetToDefaults();
        assertEquals(new ClientSettings().musicVolume(), result.settings().musicVolume());
    }
}
