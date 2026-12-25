package com.javar.items;

/**
 * Equipment slots supported by the character paperdoll and stats system.
 */
public enum EquipmentSlot {
    HEAD("Head"),
    BODY("Armor"),
    LEGS("Legs"),
    FEET("Boots"),
    NECKLACE("Necklace"),
    BACK("Back"),
    LEFT_HAND("Left Hand"),
    RIGHT_HAND("Right Hand"),
    RING_1("Ring 1"),
    RING_2("Ring 2");

    private final String displayName;

    EquipmentSlot(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
