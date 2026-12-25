package com.javar.engine;

import com.javar.appearance.PaperdollCompositor;
import com.javar.appearance.ProceduralSprites;
import com.javar.appearance.SpriteMaskProcessor;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Centralized, thread-safe classpath asset loader and cache for images, scaled sprites,
 * effect strips, character creator parts, and fonts.
 */
public final class AssetManager {

    private final Map<String, BufferedImage> rawImages = new ConcurrentHashMap<>();
    private final Map<String, BufferedImage> scaledImages = new ConcurrentHashMap<>();
    private final Map<Integer, BufferedImage[]> effectFrames = new ConcurrentHashMap<>();
    private final PaperdollCompositor paperdollCompositor;

    private final List<String> bodyParts;
    private final List<String> hairParts;
    private final List<String> clothParts;
    private final List<String> legsParts;

    private final Font titleFont;
    private final Font uiFont;
    private final Font uiBoldFont;
    private final Font smallFont;

    public AssetManager() {
        this.paperdollCompositor = new PaperdollCompositor(this::getRawImage);

        this.bodyParts = discoverSequential("characterCreator/body/body", 0, 20);
        this.hairParts = discoverSequentialWithEmpty("characterCreator/hair/hair", 1, 20);
        this.clothParts = discoverSequentialWithEmpty("characterCreator/cloth/cloth", 1, 20);
        this.legsParts = discoverSequentialWithEmpty("characterCreator/legs/legs", 1, 20);

        Font baseMartel = loadFont("fonts/martel.ttf");
        this.titleFont = baseMartel.deriveFont(Font.BOLD, 56f);
        this.uiFont = baseMartel.deriveFont(Font.PLAIN, 22f);
        this.uiBoldFont = baseMartel.deriveFont(Font.BOLD, 22f);
        this.smallFont = new Font("SansSerif", Font.BOLD, 13);

        preloadEffects();
    }

    public BufferedImage getRawImage(String resourcePath) {
        if (resourcePath == null || resourcePath.isBlank()) {
            return null;
        }
        return rawImages.computeIfAbsent(resourcePath, this::loadImage);
    }

    public BufferedImage getScaledImage(String resourcePath, int scale) {
        if (resourcePath == null || resourcePath.isBlank()) {
            return null;
        }
        String key = resourcePath + "@" + scale;
        return scaledImages.computeIfAbsent(key, k -> {
            BufferedImage raw = getRawImage(resourcePath);
            if (raw == null) {
                return null;
            }
            return scale <= 1 ? raw : PaperdollCompositor.scaleNearest(raw, scale);
        });
    }

    public BufferedImage[] getEffectFrames(int effectId) {
        return effectFrames.get(effectId);
    }

    public PaperdollCompositor paperdollCompositor() {
        return paperdollCompositor;
    }

    public List<String> bodyParts() {
        return bodyParts;
    }

    public List<String> hairParts() {
        return hairParts;
    }

    public List<String> clothParts() {
        return clothParts;
    }

    public List<String> legsParts() {
        return legsParts;
    }

    public Font titleFont() {
        return titleFont;
    }

    public Font uiFont() {
        return uiFont;
    }

    public Font uiBoldFont() {
        return uiBoldFont;
    }

    public Font smallFont() {
        return smallFont;
    }

    private void preloadEffects() {
        for (int id = 0; id < 16; id++) {
            String path = "effectsSheets/" + id + ".png";
            BufferedImage strip = getScaledImage(path, GameConfig.SCALE);
            if (strip == null) {
                continue;
            }
            int frameSize = strip.getWidth();
            int count = Math.max(1, strip.getHeight() / frameSize);
            BufferedImage[] frames = new BufferedImage[count];
            for (int f = 0; f < count; f++) {
                frames[f] = strip.getSubimage(0, f * frameSize, frameSize, frameSize);
            }
            effectFrames.put(id, frames);
        }
    }

    private List<String> discoverSequential(String prefix, int startIndex, int maxProbe) {
        List<String> found = new ArrayList<>();
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        for (int i = startIndex; i <= maxProbe; i++) {
            String path = String.format("%s%02d.png", prefix, i);
            if (cl.getResource(path) != null) {
                found.add(path);
            }
        }
        return Collections.unmodifiableList(found);
    }

    private List<String> discoverSequentialWithEmpty(String prefix, int startIndex, int maxProbe) {
        List<String> found = new ArrayList<>();
        found.add(""); // Index 0 = none / bare
        found.addAll(discoverSequential(prefix, startIndex, maxProbe));
        return Collections.unmodifiableList(found);
    }

    private BufferedImage loadImage(String resourcePath) {
        int tintIdx = resourcePath.indexOf("#tint:");
        if (tintIdx > 0) {
            String basePath = resourcePath.substring(0, tintIdx);
            String hex = resourcePath.substring(tintIdx + 6);
            BufferedImage base = getRawImage(basePath);
            if (base == null) {
                return null;
            }
            try {
                Color tint = new Color((int) Long.parseLong(hex, 16), true);
                return SpriteMaskProcessor.recolorSmart(base, tint, null, false);
            } catch (NumberFormatException ignored) {
                return base;
            }
        }
        if (resourcePath.startsWith("procedural:")) {
            return ProceduralSprites.generate(resourcePath);
        }
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                return null;
            }
            return ImageIO.read(is);
        } catch (Exception e) {
            return null;
        }
    }

    private Font loadFont(String resourcePath) {
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath)) {
            if (is != null) {
                return Font.createFont(Font.TRUETYPE_FONT, is);
            }
        } catch (Exception ignored) {
            // Fallback to serif
        }
        return new Font("Serif", Font.PLAIN, 24);
    }
}
