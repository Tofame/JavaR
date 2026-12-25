package com.javar.appearance;

import java.awt.Color;

/**
 * Tibia-style 5-channel outfit color configuration referencing {@link TibiaColorPalette} indices.
 * {@link TibiaColorPalette#ORIGINAL} (-1) preserves the source sprite's native colors.
 */
public record OutfitColors(
        int skinIndex,
        int headIndex,
        int primaryIndex,
        int secondaryIndex,
        int detailIndex
) {

    public static final OutfitColors DEFAULT = new OutfitColors(
            TibiaColorPalette.ORIGINAL, // natural body sprite
            78,                         // rich chestnut hair
            68,                         // royal blue primary cloth
            97,                         // dark leather legs
            41                          // crimson/gold trim detail
    );

    public Color skinColor() {
        return TibiaColorPalette.get(skinIndex);
    }

    public Color headColor() {
        return TibiaColorPalette.get(headIndex);
    }

    public Color primaryColor() {
        return TibiaColorPalette.get(primaryIndex);
    }

    public Color secondaryColor() {
        return TibiaColorPalette.get(secondaryIndex);
    }

    public Color detailColor() {
        return TibiaColorPalette.get(detailIndex);
    }

    public OutfitColors withSkin(int index) {
        return new OutfitColors(index, headIndex, primaryIndex, secondaryIndex, detailIndex);
    }

    public OutfitColors withHead(int index) {
        return new OutfitColors(skinIndex, index, primaryIndex, secondaryIndex, detailIndex);
    }

    public OutfitColors withPrimary(int index) {
        return new OutfitColors(skinIndex, headIndex, index, secondaryIndex, detailIndex);
    }

    public OutfitColors withSecondary(int index) {
        return new OutfitColors(skinIndex, headIndex, primaryIndex, index, detailIndex);
    }

    public OutfitColors withDetail(int index) {
        return new OutfitColors(skinIndex, headIndex, primaryIndex, secondaryIndex, index);
    }
}
