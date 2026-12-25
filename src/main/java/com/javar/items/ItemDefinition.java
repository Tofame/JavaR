package com.javar.items;

import com.javar.appearance.DirectionalDepth;

/**
 * Immutable blueprint describing an item, its combat/utility modifiers, rarity,
 * projectile behavior (e.g. bows & elemental arrows), and optional paperdoll layer.
 */
public record ItemDefinition(
        String id,
        String name,
        String description,
        ItemType type,
        ItemRarity rarity,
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
        int critChanceBonus,      // percentage 0..100
        int moveSpeedBonusPct,    // percentage boost e.g. 10 = +10%
        int attackRange,          // 0 = default melee, >100 = ranged weapon
        boolean requiresAmmo,
        boolean appliesBurnOnHit,
        boolean appliesSlowOnHit,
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

    public boolean isRangedWeapon() {
        return attackRange > 100;
    }
}
