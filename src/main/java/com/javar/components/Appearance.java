package com.javar.components;

import com.javar.appearance.OutfitColors;

import java.awt.image.BufferedImage;

/**
 * Tibia-style layered outfit configuration + cached composited paperdoll sprite sheet.
 */
public final class Appearance {

    public int bodyIndex;
    public int hairIndex;
    public int clothIndex;
    public int legsIndex;
    public OutfitColors colors;
    public boolean dirty = true;
    public BufferedImage cachedSheet;

    public Appearance(int bodyIndex, int hairIndex, int clothIndex, int legsIndex, OutfitColors colors) {
        this.bodyIndex = bodyIndex;
        this.hairIndex = hairIndex;
        this.clothIndex = clothIndex;
        this.legsIndex = legsIndex;
        this.colors = colors == null ? OutfitColors.DEFAULT : colors;
    }

    public void markDirty() {
        this.dirty = true;
    }
}
