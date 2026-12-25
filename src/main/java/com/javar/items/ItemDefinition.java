package com.javar.items;

import com.javar.appearance.DirectionalDepth;

/**
 * Immutable blueprint describing an item, its stat bonuses, and its optional paperdoll layer.
 */
public record ItemDefinition(
        String id,
        String name,
        String description,
        ItemType type,
        EquipmentSlot slot,
        String iconPath,
        String paperdollPath,
        String maskPath,
        DirectionalDepth directionalDepth,
        int paperdollZOrder,
        int attackBonus,
        int defenseBonus,
        int maxHealthBonus,
        int maxManaBonus,
        int healAmount,
        int manaRestore,
        int goldValue,
        boolean stackable
) {
    public boolean isEquippable() {
        return type == ItemType.EQUIPMENT && slot != null;
    }

    public boolean isConsumable() {
        return type == ItemType.CONSUMABLE;
    }
}
