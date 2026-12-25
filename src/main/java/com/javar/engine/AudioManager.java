package com.javar.engine;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

/**
 * Classpath-safe audio engine supporting looping background music, overlapping sound effects,
 * volume control, and graceful degradation in headless environments.
 */
public final class AudioManager {

    private final Map<SoundId, byte[]> audioCache = new EnumMap<>(SoundId.class);
    private Clip activeMusic;
    private SoundId currentMusicId;
    private boolean muted = false;
    private float masterVolume = 0.7f;

    public void playMusic(SoundId id) {
        if (id == currentMusicId && activeMusic != null && activeMusic.isRunning()) {
            return;
        }
        stopMusic();
        currentMusicId = id;
        if (muted) {
            return;
        }
        Clip clip = openClip(id);
        if (clip != null) {
            applyVolume(clip, masterVolume * 0.55f);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
            clip.start();
            activeMusic = clip;
        }
    }

    public void stopMusic() {
        if (activeMusic != null) {
            try {
                activeMusic.stop();
                activeMusic.close();
            } catch (Exception ignored) {
                // Ignore audio hardware shutdown issues
            }
            activeMusic = null;
        }
        currentMusicId = null;
    }

    public void playSfx(SoundId id) {
        if (muted || id == null) {
            return;
        }
        Clip clip = openClip(id);
        if (clip == null) {
            return;
        }
        applyVolume(clip, masterVolume);
        clip.addLineListener(event -> {
            if (event.getType() == LineEvent.Type.STOP) {
                clip.close();
            }
        });
        clip.start();
    }

    public void toggleMute() {
        muted = !muted;
        if (muted) {
            if (activeMusic != null && activeMusic.isRunning()) {
                activeMusic.stop();
            }
        } else if (currentMusicId != null) {
            SoundId resume = currentMusicId;
            currentMusicId = null;
            playMusic(resume);
        }
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMasterVolume(float volume) {
        this.masterVolume = Math.max(0.0f, Math.min(1.0f, volume));
        if (activeMusic != null) {
            applyVolume(activeMusic, masterVolume * 0.55f);
        }
    }

    private Clip openClip(SoundId id) {
        try {
            byte[] bytes = audioCache.computeIfAbsent(id, this::loadBytes);
            if (bytes == null) {
                return null;
            }
            try (AudioInputStream ais = AudioSystem.getAudioInputStream(
                    new BufferedInputStream(new java.io.ByteArrayInputStream(bytes)))) {
                Clip clip = AudioSystem.getClip();
                clip.open(ais);
                return clip;
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private byte[] loadBytes(SoundId id) {
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(id.resourcePath())) {
            return is == null ? null : is.readAllBytes();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void applyVolume(Clip clip, float linearVolume) {
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            return;
        }
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float dB = (float) (20.0 * Math.log10(Math.max(0.0001, linearVolume)));
        float clamped = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
        gain.setValue(clamped);
    }
}
