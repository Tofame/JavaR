package com.javar.appearance;

import java.awt.Color;

/**
 * Single compositable sprite layer in a paperdoll assembly.
 */
public record PaperdollLayer(
        String spritePath,
        String maskPath,
        DirectionalDepth depth,
        int zOrder,
        Color primaryTint,
        Color accentTint,
        boolean preserveEyes
) {
    public static PaperdollLayer simple(String spritePath, DirectionalDepth depth, int zOrder, Color primaryTint) {
        return new PaperdollLayer(spritePath, null, depth, zOrder, primaryTint, null, false);
    }

    public static PaperdollLayer withAccent(
            String spritePath,
            DirectionalDepth depth,
            int zOrder,
            Color primaryTint,
            Color accentTint
    ) {
        return new PaperdollLayer(spritePath, null, depth, zOrder, primaryTint, accentTint, false);
    }
}
