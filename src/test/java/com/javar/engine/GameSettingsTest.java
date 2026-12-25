package com.javar.engine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class GameSettingsTest {

    @Test
    void settingsPersistAndReloadCleanly(@TempDir Path tempDir) {
        Path file = tempDir.resolve("settings.properties");

        GameSettings saved = new GameSettings();
        saved.resolutionIndex = 3; // 1920x1080
        saved.displayMode = GameSettings.DisplayMode.BORDERLESS_FULLSCREEN;
        saved.frameLimit = GameSettings.FrameLimit.FPS_144;
        saved.masterVolumePercent = 40;
        saved.muted = true;
        saved.cameraShake = false;
        saved.showFps = false;
        saved.saveTo(file);

        GameSettings loaded = GameSettings.loadFrom(file);
        assertEquals(3, loaded.resolutionIndex);
        assertEquals(1920, loaded.resolution().width());
        assertEquals(1080, loaded.resolution().height());
        assertEquals(GameSettings.DisplayMode.BORDERLESS_FULLSCREEN, loaded.displayMode);
        assertEquals(GameSettings.FrameLimit.FPS_144, loaded.frameLimit);
        assertEquals(40, loaded.masterVolumePercent);
        assertTrue(loaded.muted);
        assertFalse(loaded.cameraShake);
        assertFalse(loaded.showFps);
    }
}
