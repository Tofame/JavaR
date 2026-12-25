package com.javar.appearance;

import java.awt.Color;

/**
 * Classic Tibia-inspired 133-color outfit palette (7 brightness/saturation rows x 19 columns).
 * Column 0 provides a neutral grayscale ramp; columns 1..18 span the full hue spectrum.
 */
public final class TibiaColorPalette {

    public static final int ROWS = 7;
    public static final int COLS = 19;
    public static final int SIZE = ROWS * COLS; // 133 colors
    public static final int ORIGINAL = -1;

    private static final Color[] COLORS = new Color[SIZE];

    static {
        // Row 0: pure white to soft pastels
        // Rows 1..6: vivid to deep shades, with column 0 as grayscale ramp
        float[] grayBrightness = {1.00f, 0.85f, 0.70f, 0.55f, 0.40f, 0.25f, 0.12f};
        float[] rowSaturation  = {0.35f, 0.65f, 0.90f, 1.00f, 0.95f, 0.85f, 0.75f};
        float[] rowBrightness  = {0.98f, 0.95f, 0.90f, 0.78f, 0.62f, 0.45f, 0.28f};

        for (int row = 0; row < ROWS; row++) {
            int g = Math.round(grayBrightness[row] * 255f);
            COLORS[row * COLS] = new Color(g, g, g);

            for (int col = 1; col < COLS; col++) {
                float hue = (col - 1) / (float) (COLS - 1);
                COLORS[row * COLS + col] = Color.getHSBColor(hue, rowSaturation[row], rowBrightness[row]);
            }
        }
    }

    private TibiaColorPalette() {
    }

    public static Color get(int index) {
        if (index < 0) {
            return null;
        }
        return COLORS[Math.floorMod(index, SIZE)];
    }

    public static int clampIndex(int index) {
        if (index < ORIGINAL) {
            return SIZE - 1;
        }
        if (index >= SIZE) {
            return ORIGINAL;
        }
        return index;
    }

    public static int wrapPaletteIndex(int index) {
        return Math.floorMod(index, SIZE);
    }
}
