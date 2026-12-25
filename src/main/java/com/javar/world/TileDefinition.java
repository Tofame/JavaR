package com.javar.world;

/**
 * Immutable tile metadata.
 */
public record TileDefinition(
        int id,
        String spritePath,
        boolean solid,
        double speedMultiplier
) {
}
