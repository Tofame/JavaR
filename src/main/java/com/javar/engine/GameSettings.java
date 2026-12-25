package com.javar.engine;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Persistent display, audio, and gameplay settings saved to {@code ~/.javar/settings.properties}.
 */
public final class GameSettings {

    public enum DisplayMode {
        WINDOWED("Windowed"),
        MAXIMIZED("Maximized"),
        BORDERLESS_FULLSCREEN("Fullscreen");

        public final String label;

        DisplayMode(String label) {
            this.label = label;
        }
    }

    public enum FrameLimit {
        VSYNC_60("VSync (60 FPS)", 60, true),
        FPS_120("120 FPS", 120, false),
        FPS_144("144 FPS", 144, false),
        UNLIMITED("Unlimited", 0, false);

        public final String label;
        public final int fpsCap;
        public final boolean vsync;

        FrameLimit(String label, int fpsCap, boolean vsync) {
            this.label = label;
            this.fpsCap = fpsCap;
            this.vsync = vsync;
        }
    }

    public record Resolution(int width, int height, String label) {
    }

    public static final Resolution[] RESOLUTIONS = {
            new Resolution(1280, 720, "1280 × 720 (HD)"),
            new Resolution(1280, 896, "1280 × 896 (Native)"),
            new Resolution(1600, 900, "1600 × 900 (HD+)"),
            new Resolution(1920, 1080, "1920 × 1080 (Full HD)"),
            new Resolution(2560, 1440, "2560 × 1440 (QHD)")
    };

    private static final Path DEFAULT_PATH = Path.of(System.getProperty("user.home"), ".javar", "settings.properties");

    public int resolutionIndex = 1; // 1280x896 native
    public DisplayMode displayMode = DisplayMode.WINDOWED;
    public FrameLimit frameLimit = FrameLimit.VSYNC_60;
    public int masterVolumePercent = 70; // 0..100
    public boolean muted = false;
    public boolean cameraShake = true;
    public boolean showFps = true;

    public Resolution resolution() {
        int idx = Math.floorMod(resolutionIndex, RESOLUTIONS.length);
        return RESOLUTIONS[idx];
    }

    public void resetDefaults() {
        resolutionIndex = 1;
        displayMode = DisplayMode.WINDOWED;
        frameLimit = FrameLimit.VSYNC_60;
        masterVolumePercent = 70;
        muted = false;
        cameraShake = true;
        showFps = true;
    }

    public static GameSettings loadDefault() {
        return loadFrom(DEFAULT_PATH);
    }

    public void saveDefault() {
        saveTo(DEFAULT_PATH);
    }

    public static GameSettings loadFrom(Path path) {
        GameSettings s = new GameSettings();
        if (path == null || !Files.exists(path)) {
            return s;
        }
        Properties p = new Properties();
        try (InputStream is = Files.newInputStream(path)) {
            p.load(is);
            s.resolutionIndex = parseInt(p.getProperty("resolutionIndex"), 1, 0, RESOLUTIONS.length - 1);
            s.displayMode = parseEnum(DisplayMode.class, p.getProperty("displayMode"), DisplayMode.WINDOWED);
            s.frameLimit = parseEnum(FrameLimit.class, p.getProperty("frameLimit"), FrameLimit.VSYNC_60);
            s.masterVolumePercent = parseInt(p.getProperty("masterVolumePercent"), 70, 0, 100);
            s.muted = Boolean.parseBoolean(p.getProperty("muted", "false"));
            s.cameraShake = Boolean.parseBoolean(p.getProperty("cameraShake", "true"));
            s.showFps = Boolean.parseBoolean(p.getProperty("showFps", "true"));
        } catch (IOException ignored) {
            // Fall back to defaults on unreadable config
        }
        return s;
    }

    public void saveTo(Path path) {
        if (path == null) {
            return;
        }
        Properties p = new Properties();
        p.setProperty("resolutionIndex", Integer.toString(resolutionIndex));
        p.setProperty("displayMode", displayMode.name());
        p.setProperty("frameLimit", frameLimit.name());
        p.setProperty("masterVolumePercent", Integer.toString(masterVolumePercent));
        p.setProperty("muted", Boolean.toString(muted));
        p.setProperty("cameraShake", Boolean.toString(cameraShake));
        p.setProperty("showFps", Boolean.toString(showFps));
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream os = Files.newOutputStream(path)) {
                p.store(os, "JavaR Engine Settings");
            }
        } catch (IOException ignored) {
            // Ignore write errors on read-only environments
        }
    }

    private static int parseInt(String raw, int fallback, int min, int max) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(raw.trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String raw, E fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, raw.trim());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
