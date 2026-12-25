package com.javar.appearance;

import java.util.List;

/**
 * Immutable cache key describing a full layered paperdoll character sheet.
 */
public record PaperdollSpec(
        PaperdollLayer bodyLayer,
        List<PaperdollLayer> overlayLayers,
        OutfitColors outfitColors,
        int scale
) {
    public PaperdollSpec {
        overlayLayers = List.copyOf(overlayLayers);
    }
}
