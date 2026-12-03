package com.viscera.client.ui.audio;

import com.viscera.client.ui.state.ClientSettings;
import java.io.StringReader;
import java.io.StringWriter;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class MusicSettingsTest {
    @Test void musicSurvivesExportImportAndCopy() throws Exception {
        ClientSettings original = new ClientSettings();
        original.setMusicVolume(0.23);
        original.setMusicTrack("bgm_deep_sanctum");
        original.setSfxVolume(0.67);
        StringWriter text = new StringWriter();
        original.export(text);
        ClientSettings restored = ClientSettings.importFrom(new StringReader(text.toString())).settings();
        ClientSettings target = new ClientSettings();
        target.copyFrom(restored);
        assertEquals(0.23, target.musicVolume());
        assertEquals("bgm_deep_sanctum", target.musicTrack());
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
    @Test void selectionOverridesContextAndAutomaticRestoresIt() {
        assertEquals("bgm_main_menu", MusicPlayer.selectedTrack("bgm_main_menu", "automatic"));
        assertEquals("bgm_deep_sanctum", MusicPlayer.selectedTrack("bgm_warden_encounter", "bgm_deep_sanctum"));
        assertEquals("bgm_warden_encounter", MusicPlayer.selectedTrack("bgm_warden_encounter", "automatic"));
    }

    @Test void unknownAndLegacyChoicesDefaultToAutomatic() throws Exception {
        assertEquals("automatic", ClientSettings.importFrom(new StringReader("")).settings().musicTrack());
        var invalid = ClientSettings.importFrom(new StringReader("audio.track=missing"));
        assertEquals("automatic", invalid.settings().musicTrack());
        assertFalse(invalid.warnings().isEmpty());
        var settings = new ClientSettings();
        for (String track : ClientSettings.MUSIC_TRACKS) {
            settings.setMusicTrack(track);
            assertEquals(track, settings.musicTrack());
        }
        settings.resetToDefaults();
        assertEquals("automatic", settings.musicTrack());
        settings.setMusicTrack(null);
        assertEquals("automatic", settings.musicTrack());
    }

    @Test void repeatedEffectsHaveBoundedPlaybackDurations() {
        assertEquals(160, SoundEffects.durationMillis("hosts/step_light.mp3"));
        assertEquals(120, SoundEffects.durationMillis("belief/preview_tick.mp3"));
        assertEquals(3000, SoundEffects.durationMillis("progression/victory_stinger.mp3"));
        assertEquals(1400, SoundEffects.durationMillis("abilities/ability_echo.mp3"));
    }

    @Test void effectsDuckBgmTo65PercentWithoutMuting() {
        ClientSettings settings = new ClientSettings();
        settings.setMasterVolume(1.0);
        settings.setMusicVolume(1.0);
        long future = System.currentTimeMillis() + 60_000;
        double normal = MusicPlayer.targetVolume(settings, future);
        MusicPlayer.duck(500);
        double ducked = MusicPlayer.targetVolume(settings, System.currentTimeMillis());
        assertTrue(ducked > 0, "BGM must never be muted by effects");
        assertEquals(normal * MusicPlayer.DUCK_FACTOR, ducked, 1e-6);
    }

    @Test void resourceLoaderResolvesRelativeAndClasspathAssets() {
        assertNotNull(com.viscera.client.ui.ResourceLoader.url(MusicSettingsTest.class,
                "/manifest.json"));
        assertNotNull(com.viscera.client.ui.ResourceLoader.url(MusicSettingsTest.class,
                "db/migration/V001__init_schema.sql"));

        assumeTrue(MusicSettingsTest.class.getResource("/audio/background/bgm_main_menu.mp3") != null,
                "asset pack not installed");
        assertNotNull(com.viscera.client.ui.ResourceLoader.url(MusicSettingsTest.class,
                "/audio/background/bgm_main_menu.mp3"));
        assertNotNull(com.viscera.client.ui.ResourceLoader.url(MusicSettingsTest.class,
                "environment/tiles/hospital/doors/door_01.png"));
    }
}
