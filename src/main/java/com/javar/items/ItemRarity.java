package com.javar.items;

import java.awt.Color;

/**
 * Equipment rarity tiers controlling tooltip/border colors and loot prestige.
 */
public enum ItemRarity {
    COMMON("Common", new Color(195, 200, 210)),
    UNCOMMON("Uncommon", new Color(85, 220, 125)),
    RARE("Rare", new Color(85, 165, 255)),
    EPIC("Epic", new Color(190, 110, 255)),
    LEGENDARY("Legendary", new Color(255, 195, 65));

    public final String label;
    public final Color color;

    ItemRarity(String label, Color color) {
        this.label = label;
        this.color = color;
    }
}
