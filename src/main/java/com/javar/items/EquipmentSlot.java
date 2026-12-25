package com.javar.items;

/**
 * Equipment slots arranged in a classic 3x4 character doll layout.
 */
public enum EquipmentSlot {
    NECKLACE("Amulet"),
    HEAD("Helmet"),
    BACK("Back"),
    LEFT_HAND("L-Hand"),
    BODY("Armor"),
    RIGHT_HAND("R-Hand"),
    RING("Ring"),
    LEGS("Legs"),
    AMMO("Ammo"),
    FEET("Boots");

    private final String displayName;

    EquipmentSlot(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
