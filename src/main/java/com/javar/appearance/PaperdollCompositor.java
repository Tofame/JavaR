package com.javar.appearance;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Composites layered, Tibia-masked paperdoll sprite sheets with per-direction depth ordering
 * and an LRU cache so zero pixel blending occurs during per-frame rendering.
 */
public final class PaperdollCompositor {

    public static final int SHEET_COLS = 4;
    public static final int SHEET_ROWS = 3;

    private static final int MAX_CACHE_ENTRIES = 64;

    private final Function<String, BufferedImage> imageLoader;
    private final Map<PaperdollSpec, BufferedImage> cache = new LinkedHashMap<>(32, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<PaperdollSpec, BufferedImage> eldest) {
            return size() > MAX_CACHE_ENTRIES;
        }
    };

    public PaperdollCompositor(Function<String, BufferedImage> imageLoader) {
        this.imageLoader = imageLoader;
    }

    /**
     * Returns the composited and scaled sprite sheet for the given spec, using the cache when available.
     */
    public synchronized BufferedImage compose(PaperdollSpec spec) {
        BufferedImage cached = cache.get(spec);
        if (cached != null) {
            return cached;
        }

        BufferedImage bodyImg = processLayer(spec.bodyLayer(), spec.outfitColors());
        if (bodyImg == null) {
            throw new IllegalStateException("Missing base body sprite: " + spec.bodyLayer().spritePath());
        }

        int baseW = bodyImg.getWidth();
        int baseH = bodyImg.getHeight();
        int frameW = baseW / SHEET_COLS;

        List<PaperdollLayer> sortedOverlays = new ArrayList<>(spec.overlayLayers());
        sortedOverlays.sort(Comparator.comparingInt(PaperdollLayer::zOrder));

        List<PreparedLayer> prepared = new ArrayList<>(sortedOverlays.size());
        for (PaperdollLayer layer : sortedOverlays) {
            if (layer.spritePath() == null || layer.spritePath().isBlank()) {
                continue;
            }
            BufferedImage img = processLayer(layer, spec.outfitColors());
            if (img != null) {
                prepared.add(new PreparedLayer(layer, img));
            }
        }

        BufferedImage composited = new BufferedImage(baseW, baseH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = composited.createGraphics();
        try {
            for (Direction dir : Direction.values()) {
                int colX = dir.sheetColumn() * frameW;

                // 1. Layers behind body for this direction (e.g., cape when facing down, far hand)
                for (PreparedLayer p : prepared) {
                    if (!p.layer().depth().isAboveBody(dir)) {
                        drawColumn(g, p.image(), colX, frameW, baseH);
                    }
                }

                // 2. Base body column
                drawColumn(g, bodyImg, colX, frameW, baseH);

                // 3. Layers in front of body for this direction (hair, cloth, armor, near hand)
                for (PreparedLayer p : prepared) {
                    if (p.layer().depth().isAboveBody(dir)) {
                        drawColumn(g, p.image(), colX, frameW, baseH);
                    }
                }
            }
        } finally {
            g.dispose();
        }

        BufferedImage result = spec.scale() > 1 ? scaleNearest(composited, spec.scale()) : composited;
        cache.put(spec, result);
        return result;
    }

    /**
     * Extracts a single frame sub-image for a given facing direction and row (0 = idle, 1 = walk1, 2 = walk2).
     */
    public static BufferedImage extractFrame(BufferedImage sheet, Direction direction, int row) {
        int frameW = sheet.getWidth() / SHEET_COLS;
        int frameH = sheet.getHeight() / SHEET_ROWS;
        int clampedRow = Math.max(0, Math.min(SHEET_ROWS - 1, row));
        return sheet.getSubimage(direction.sheetColumn() * frameW, clampedRow * frameH, frameW, frameH);
    }

    public static BufferedImage scaleNearest(BufferedImage source, int scale) {
        int w = source.getWidth() * scale;
        int h = source.getHeight() * scale;
        BufferedImage scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(source, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return scaled;
    }

    public synchronized int cacheSize() {
        return cache.size();
    }

    public synchronized void clearCache() {
        cache.clear();
    }

    private BufferedImage processLayer(PaperdollLayer layer, OutfitColors outfitColors) {
        BufferedImage base = imageLoader.apply(layer.spritePath());
        if (base == null) {
            return null;
        }
        if (layer.maskPath() != null) {
            BufferedImage mask = imageLoader.apply(layer.maskPath());
            if (mask != null) {
                return SpriteMaskProcessor.applyExplicitMask(base, mask, outfitColors);
            }
        }
        return SpriteMaskProcessor.recolorSmart(base, layer.primaryTint(), layer.accentTint(), layer.preserveEyes());
    }

    private static void drawColumn(Graphics2D g, BufferedImage sheet, int colX, int frameW, int sheetH) {
        if (colX + frameW > sheet.getWidth() || sheetH > sheet.getHeight()) {
            return;
        }
        g.drawImage(sheet, colX, 0, colX + frameW, sheetH, colX, 0, colX + frameW, sheetH, null);
    }

    private record PreparedLayer(PaperdollLayer layer, BufferedImage image) {
    }
}
