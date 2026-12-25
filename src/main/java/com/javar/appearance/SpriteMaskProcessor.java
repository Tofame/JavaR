package com.javar.appearance;

import java.awt.Color;
import java.awt.image.BufferedImage;

/**
 * Pixel-level color masking and luminance-preserving recoloring engine inspired by Tibia's
 * 4-channel outfit mask pipeline.
 *
 * <p>Supports two modes:
 * <ol>
 *   <li><b>Explicit RGBA Mask</b>: Yellow (R+G) = Head/Hair, Red (R) = Primary, Green (G) = Secondary,
 *       Blue (B) = Detail. Unmasked pixels remain untouched (preserving outlines, eyes, steel highlights).</li>
 *   <li><b>Smart Luminance Recolor</b>: For sprites without an explicit mask file, recolors pixels
 *       while preserving pixel-art dark outlines, optional eye highlights, and dual-tone accents.</li>
 * </ol>
 */
public final class SpriteMaskProcessor {

    private static final float OUTLINE_LUMA_THRESHOLD = 0.13f;

    private SpriteMaskProcessor() {
    }

    /**
     * Applies a classic Tibia 4-channel mask image onto a base sprite.
     */
    public static BufferedImage applyExplicitMask(BufferedImage base, BufferedImage mask, OutfitColors colors) {
        int width = base.getWidth();
        int height = base.getHeight();
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        int[] basePixels = base.getRGB(0, 0, width, height, null, 0, width);
        int[] maskPixels = mask.getRGB(0, 0, width, height, null, 0, width);
        int[] outPixels = new int[basePixels.length];

        for (int i = 0; i < basePixels.length; i++) {
            int argb = basePixels[i];
            int alpha = (argb >>> 24) & 0xFF;
            if (alpha == 0) {
                outPixels[i] = 0;
                continue;
            }

            int mArgb = maskPixels[i];
            int mAlpha = (mArgb >>> 24) & 0xFF;
            if (mAlpha < 128) {
                outPixels[i] = argb;
                continue;
            }

            int mr = (mArgb >>> 16) & 0xFF;
            int mg = (mArgb >>> 8) & 0xFF;
            int mb = mArgb & 0xFF;

            Color target = resolveMaskChannelColor(mr, mg, mb, colors);
            if (target == null) {
                outPixels[i] = argb;
            } else {
                outPixels[i] = multiplyColor(argb, target, 1.0f);
            }
        }

        out.setRGB(0, 0, width, height, outPixels, 0, width);
        return out;
    }

    /**
     * Recolors a sprite layer using normalized luminance so pixel-art shading and dark outlines stay crisp.
     *
     * @param base             source sprite sheet
     * @param primaryTarget    main tint color (null = keep original)
     * @param accentTarget     optional secondary/accent tint for contrasting warm accents (e.g. red trim on green armor)
     * @param preserveEyes     if true, keeps bright cool/white eye pixels untouched (for body sheets)
     */
    public static BufferedImage recolorSmart(
            BufferedImage base,
            Color primaryTarget,
            Color accentTarget,
            boolean preserveEyes
    ) {
        if (primaryTarget == null && accentTarget == null) {
            return base;
        }

        int width = base.getWidth();
        int height = base.getHeight();
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

        int[] src = base.getRGB(0, 0, width, height, null, 0, width);
        int[] dst = new int[src.length];

        // Compute max luminance of non-outline pixels so dark sprites (e.g. dark hair) still brighten nicely
        float maxLuma = 0.01f;
        for (int argb : src) {
            if (((argb >>> 24) & 0xFF) == 0) {
                continue;
            }
            float luma = luminance(argb);
            if (luma > maxLuma) {
                maxLuma = luma;
            }
        }
        float gain = Math.min(2.2f, 0.92f / Math.max(0.25f, maxLuma));

        for (int i = 0; i < src.length; i++) {
            int argb = src[i];
            int alpha = (argb >>> 24) & 0xFF;
            if (alpha == 0) {
                dst[i] = 0;
                continue;
            }

            float luma = luminance(argb);
            if (luma < OUTLINE_LUMA_THRESHOLD) {
                dst[i] = argb; // preserve crisp pixel-art outline
                continue;
            }

            if (preserveEyes && isEyePixel(argb)) {
                dst[i] = argb;
                continue;
            }

            Color chosen = primaryTarget;
            if (accentTarget != null && isAccentPixel(argb)) {
                chosen = accentTarget;
            }

            if (chosen == null) {
                dst[i] = argb;
            } else {
                dst[i] = tintByLuminance(alpha, luma * gain, chosen);
            }
        }

        out.setRGB(0, 0, width, height, dst, 0, width);
        return out;
    }

    private static Color resolveMaskChannelColor(int mr, int mg, int mb, OutfitColors colors) {
        boolean r = mr >= 128;
        boolean g = mg >= 128;
        boolean b = mb >= 128;

        if (r && g && !b) {
            return colors.headColor();       // Yellow -> Head / Hair
        }
        if (r && !g && !b) {
            return colors.primaryColor();    // Red -> Primary
        }
        if (!r && g && !b) {
            return colors.secondaryColor();  // Green -> Secondary
        }
        if (!r && !g && b) {
            return colors.detailColor();     // Blue -> Detail
        }
        return null;
    }

    private static boolean isEyePixel(int argb) {
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        // Eyes in body sheets are cool cyan/blue or near-white highlights
        boolean coolCyan = b > r + 20 && g > r + 10;
        boolean brightWhite = r > 220 && g > 220 && b > 220;
        return coolCyan || brightWhite;
    }

    private static boolean isAccentPixel(int argb) {
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        // Detect distinct red/warm trim (e.g. collar/ties on armor01.png)
        return r > 120 && r > g + 45 && r > b + 45;
    }

    private static float luminance(int argb) {
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        return (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
    }

    private static int multiplyColor(int argb, Color target, float boost) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        int nr = clampByte(Math.round((r * target.getRed() / 255f) * boost));
        int ng = clampByte(Math.round((g * target.getGreen() / 255f) * boost));
        int nb = clampByte(Math.round((b * target.getBlue() / 255f) * boost));
        return (a << 24) | (nr << 16) | (ng << 8) | nb;
    }

    private static int tintByLuminance(int alpha, float normalizedLuma, Color target) {
        float l = Math.max(0.12f, Math.min(1.15f, normalizedLuma));
        int r = clampByte(Math.round(target.getRed() * l));
        int g = clampByte(Math.round(target.getGreen() * l));
        int b = clampByte(Math.round(target.getBlue() * l));
        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }

    private static int clampByte(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
