package com.javar.items;

import com.javar.appearance.DirectionalDepth;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry of all built-in items, equipment paperdolls, and consumables.
 */
public final class ItemRegistry {

    private static final Map<String, ItemDefinition> ITEMS = new LinkedHashMap<>();

    static {
        register(new ItemDefinition(
                "iron_dagger_rh", "Steel Dagger", "Balanced right-hand blade. (+10 ATK)",
                ItemType.EQUIPMENT, EquipmentSlot.RIGHT_HAND,
                "objects/sword_normal.png", "paperDolls/RH/knife01.png", null,
                DirectionalDepth.RIGHT_HAND, 40,
                10, 0, 0, 0, 0, 0, 45, false
        ));
        register(new ItemDefinition(
                "offhand_dagger", "Parrying Dagger", "Swift left-hand dagger. (+6 ATK, +2 DEF)",
                ItemType.EQUIPMENT, EquipmentSlot.LEFT_HAND,
                "objects/sword_normal.png", "paperDolls/LH/knife01.png", null,
                DirectionalDepth.LEFT_HAND, 35,
                6, 2, 0, 0, 0, 0, 40, false
        ));
        register(new ItemDefinition(
                "battle_axe", "Executioner Axe", "Heavy axe with brutal cleave. (+16 ATK)",
                ItemType.EQUIPMENT, EquipmentSlot.RIGHT_HAND,
                "objects/axe.png", "paperDolls/RH/knife01.png", null,
                DirectionalDepth.RIGHT_HAND, 40,
                16, 0, 0, 0, 0, 0, 85, false
        ));
        register(new ItemDefinition(
                "ranger_armor", "Ranger Tunic", "Reinforced tunic dyed to your outfit colors. (+6 DEF, +30 HP)",
                ItemType.EQUIPMENT, EquipmentSlot.BODY,
                "objects/shield_wood.png", "paperDolls/Armor/armor01.png", null,
                DirectionalDepth.ALWAYS_ABOVE, 25,
                0, 6, 30, 0, 0, 0, 70, false
        ));
        register(new ItemDefinition(
                "arcane_robe", "Arcane Vestments", "Enchanted tunic boosting mana reserves. (+4 DEF, +50 MP)",
                ItemType.EQUIPMENT, EquipmentSlot.BODY,
                "objects/shield_blue.png", "paperDolls/Armor/armor01.png", null,
                DirectionalDepth.ALWAYS_ABOVE, 25,
                2, 4, 10, 50, 0, 0, 80, false
        ));
        register(new ItemDefinition(
                "wooden_shield", "Oak Shield", "Sturdy wooden buckler. (+5 DEF)",
                ItemType.EQUIPMENT, EquipmentSlot.LEFT_HAND,
                "objects/shield_wood.png", null, null,
                DirectionalDepth.LEFT_HAND, 35,
                0, 5, 10, 0, 0, 0, 35, false
        ));
        register(new ItemDefinition(
                "sapphire_shield", "Sapphire Aegis", "Runed shield humming with mana. (+9 DEF, +20 MP)",
                ItemType.EQUIPMENT, EquipmentSlot.LEFT_HAND,
                "objects/shield_blue.png", null, null,
                DirectionalDepth.LEFT_HAND, 35,
                0, 9, 15, 20, 0, 0, 95, false
        ));
        register(new ItemDefinition(
                "swift_boots", "Trailblazer Boots", "Supple leather boots. (+3 DEF)",
                ItemType.EQUIPMENT, EquipmentSlot.FEET,
                "objects/boots.png", null, null,
                DirectionalDepth.ALWAYS_ABOVE, 18,
                0, 3, 10, 0, 0, 0, 30, false
        ));
        register(new ItemDefinition(
                "health_potion", "Crimson Potion", "Restores 60 HP immediately.",
                ItemType.CONSUMABLE, null,
                "objects/potion_red.png", null, null,
                DirectionalDepth.ALWAYS_ABOVE, 0,
                0, 0, 0, 0, 60, 0, 15, true
        ));
        register(new ItemDefinition(
                "mana_crystal", "Mana Crystal", "Restores 50 MP immediately.",
                ItemType.CONSUMABLE, null,
                "objects/manacrystal_full.png", null, null,
                DirectionalDepth.ALWAYS_ABOVE, 0,
                0, 0, 0, 0, 0, 50, 15, true
        ));
        register(new ItemDefinition(
                "iron_key", "Iron Key", "Unlocks sturdy doors.",
                ItemType.KEY, null,
                "objects/key.png", null, null,
                DirectionalDepth.ALWAYS_ABOVE, 0,
                0, 0, 0, 0, 0, 0, 20, true
        ));
        register(new ItemDefinition(
                "bronze_coin", "Gold Coin", "Realm currency.",
                ItemType.CURRENCY, null,
                "objects/coin_bronze.png", null, null,
                DirectionalDepth.ALWAYS_ABOVE, 0,
                0, 0, 0, 0, 0, 0, 1, true
        ));
    }

    private ItemRegistry() {
    }

    private static void register(ItemDefinition def) {
        ITEMS.put(def.id(), def);
    }

    public static ItemDefinition get(String id) {
        ItemDefinition def = ITEMS.get(id);
        if (def == null) {
            throw new IllegalArgumentException("Unknown item id: " + id);
        }
        return def;
    }

    public static Map<String, ItemDefinition> all() {
        return Collections.unmodifiableMap(ITEMS);
    }
}
