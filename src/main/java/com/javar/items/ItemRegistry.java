package com.javar.items;

import com.javar.appearance.DirectionalDepth;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry of all weapons (melee & bows), ammunition, armor, accessories, and consumables.
 */
public final class ItemRegistry {

    private static final Map<String, ItemDefinition> ITEMS = new LinkedHashMap<>();

    static {
        // --- Weapons ---
        register(equip("iron_dagger_rh", "Steel Dagger", "Balanced right-hand blade.",
                ItemRarity.COMMON, EquipmentSlot.RIGHT_HAND,
                "objects/sword_normal.png", "paperDolls/RH/knife01.png", DirectionalDepth.RIGHT_HAND, 40,
                10, 0, 0, 0, 5, 0, 0, false, false, false, 45, false));

        register(equip("offhand_dagger", "Parrying Dagger", "Swift off-hand blade with deflective guard.",
                ItemRarity.UNCOMMON, EquipmentSlot.LEFT_HAND,
                "objects/sword_normal.png", "paperDolls/LH/knife01.png", DirectionalDepth.LEFT_HAND, 35,
                7, 3, 0, 0, 8, 0, 0, false, false, false, 55, false));

        register(equip("battle_axe", "Executioner Axe", "Heavy cleaving axe with devastating criticals.",
                ItemRarity.RARE, EquipmentSlot.RIGHT_HAND,
                "objects/axe.png", "paperDolls/RH/knife01.png", DirectionalDepth.RIGHT_HAND, 40,
                19, 0, 10, 0, 14, 0, 0, false, false, false, 120, false));

        register(equip("recurve_bow", "Recurve Bow", "Supple yew bow firing arrows from your Ammo slot.",
                ItemRarity.UNCOMMON, EquipmentSlot.RIGHT_HAND,
                "objects/pickaxe.png", "paperDolls/RH/knife01.png", DirectionalDepth.RIGHT_HAND, 40,
                13, 0, 0, 0, 10, 4, 340, true, false, false, 95, false));

        register(equip("elven_longbow", "Elven Longbow", "Masterwork bow with lethal range and wind-blessed draw.",
                ItemRarity.EPIC, EquipmentSlot.RIGHT_HAND,
                "objects/pickaxe.png", "paperDolls/RH/knife01.png", DirectionalDepth.RIGHT_HAND, 40,
                21, 0, 10, 15, 18, 10, 400, true, false, false, 240, false));

        register(equip("ember_staff", "Staff of Embers", "Scorching focus that ignites foes at range.",
                ItemRarity.RARE, EquipmentSlot.RIGHT_HAND,
                "objects/lantern.png", "paperDolls/RH/knife01.png", DirectionalDepth.RIGHT_HAND, 40,
                12, 0, 0, 45, 8, 0, 300, false, true, false, 150, false));

        // --- Ammunition (Ammo Slot) ---
        register(equip("steel_arrows", "Steel Arrows", "Crisp broadhead arrows for bows.",
                ItemRarity.COMMON, EquipmentSlot.AMMO,
                "objects/sword_normal.png", null, DirectionalDepth.ALWAYS_ABOVE, 0,
                5, 0, 0, 0, 4, 0, 0, false, false, false, 2, true));

        register(equip("flaming_arrows", "Flaming Arrows", "Oil-soaked arrows that set enemies ablaze on hit.",
                ItemRarity.RARE, EquipmentSlot.AMMO,
                "objects/lantern.png", null, DirectionalDepth.ALWAYS_ABOVE, 0,
                9, 0, 0, 0, 8, 0, 0, false, true, false, 6, true));

        register(equip("frost_arrows", "Frostbite Arrows", "Chilled tips that slow enemies on impact.",
                ItemRarity.RARE, EquipmentSlot.AMMO,
                "objects/manacrystal_full.png", null, DirectionalDepth.ALWAYS_ABOVE, 0,
                8, 0, 0, 0, 6, 0, 0, false, false, true, 6, true));

        // --- Armor & Shields ---
        register(equip("ranger_armor", "Ranger Tunic", "Reinforced leather tunic dyed to your outfit colors.",
                ItemRarity.UNCOMMON, EquipmentSlot.BODY,
                "objects/shield_wood.png", "paperDolls/Armor/armor01.png", DirectionalDepth.ALWAYS_ABOVE, 25,
                0, 6, 30, 0, 0, 4, 0, false, false, false, 80, false));

        register(equip("knight_plate", "Vanguard Plate", "Heavy forged cuirass built for frontline brawls.",
                ItemRarity.RARE, EquipmentSlot.BODY,
                "objects/door_iron.png", "paperDolls/Armor/armor01.png", DirectionalDepth.ALWAYS_ABOVE, 25,
                2, 12, 55, 0, 0, 0, 0, false, false, false, 165, false));

        register(equip("arcane_robe", "Arcane Vestments", "Runed silk tunic amplifying mana reserves.",
                ItemRarity.RARE, EquipmentSlot.BODY,
                "objects/shield_blue.png", "paperDolls/Armor/armor01.png", DirectionalDepth.ALWAYS_ABOVE, 25,
                3, 5, 15, 65, 5, 0, 0, false, false, false, 145, false));

        register(equip("wooden_shield", "Oak Shield", "Sturdy wooden buckler.",
                ItemRarity.COMMON, EquipmentSlot.LEFT_HAND,
                "objects/shield_wood.png", null, DirectionalDepth.LEFT_HAND, 35,
                0, 6, 15, 0, 0, 0, 0, false, false, false, 45, false));

        register(equip("sapphire_shield", "Sapphire Aegis", "Runed shield humming with protective wards.",
                ItemRarity.EPIC, EquipmentSlot.LEFT_HAND,
                "objects/shield_blue.png", null, DirectionalDepth.LEFT_HAND, 35,
                0, 12, 30, 30, 0, 0, 0, false, false, false, 210, false));

        // --- Helm, Legs, Boots, Accessories ---
        register(equip("iron_helm", "Steel Greathelm", "Riveted helm guarding against heavy blows.",
                ItemRarity.UNCOMMON, EquipmentSlot.HEAD,
                "objects/shield_wood.png", null, DirectionalDepth.ALWAYS_ABOVE, 28,
                0, 5, 25, 0, 0, 0, 0, false, false, false, 70, false));

        register(equip("leather_greaves", "Scout Greaves", "Flexible reinforced leg guards.",
                ItemRarity.UNCOMMON, EquipmentSlot.LEGS,
                "objects/boots.png", null, DirectionalDepth.ALWAYS_ABOVE, 15,
                0, 4, 20, 0, 0, 4, 0, false, false, false, 65, false));

        register(equip("swift_boots", "Trailblazer Boots", "Supple enchanted boots boosting stride speed.",
                ItemRarity.RARE, EquipmentSlot.FEET,
                "objects/boots.png", null, DirectionalDepth.ALWAYS_ABOVE, 18,
                0, 3, 10, 0, 0, 12, 0, false, false, false, 110, false));

        register(equip("vitality_amulet", "Amulet of Vitality", "Warm ruby pendant pulsing with life force.",
                ItemRarity.RARE, EquipmentSlot.NECKLACE,
                "objects/heart_full.png", null, DirectionalDepth.ALWAYS_ABOVE, 30,
                0, 3, 45, 15, 0, 0, 0, false, false, false, 130, false));

        register(equip("hunters_ring", "Hunter's Signet", "Sharpens aim, critical precision, and footwork.",
                ItemRarity.EPIC, EquipmentSlot.RING,
                "objects/coin_bronze.png", null, DirectionalDepth.ALWAYS_ABOVE, 0,
                5, 0, 0, 0, 12, 6, 0, false, false, false, 175, false));

        register(equip("traveler_pack", "Explorer's Pack", "12-slot backpack container. Click to open!",
                ItemRarity.UNCOMMON, EquipmentSlot.BACK,
                "objects/tent.png", null, DirectionalDepth.BACK_CAPE, 5,
                0, 2, 15, 15, 0, 4, 0, false, false, false, 60, false));

        register(equip("leather_pouch", "Supply Pouch", "8-slot nested pouch that fits inside any backpack.",
                ItemRarity.COMMON, EquipmentSlot.BACK,
                "objects/chest.png", null, DirectionalDepth.BACK_CAPE, 5,
                0, 0, 0, 0, 0, 0, 0, false, false, false, 30, false));

        // --- Consumables & Keys ---
        register(new ItemDefinition(
                "health_potion", "Crimson Potion", "Restores 65 HP immediately.",
                ItemType.CONSUMABLE, ItemRarity.COMMON, null,
                "objects/potion_red.png", null, null, DirectionalDepth.ALWAYS_ABOVE, 0,
                0, 0, 0, 0, 0, 0, 0, false, false, false,
                65, 0, 15, true
        ));
        register(new ItemDefinition(
                "mana_crystal", "Mana Crystal", "Restores 55 MP immediately.",
                ItemType.CONSUMABLE, ItemRarity.COMMON, null,
                "objects/manacrystal_full.png", null, null, DirectionalDepth.ALWAYS_ABOVE, 0,
                0, 0, 0, 0, 0, 0, 0, false, false, false,
                0, 55, 15, true
        ));
        register(new ItemDefinition(
                "iron_key", "Iron Key", "Unlocks sturdy doors.",
                ItemType.KEY, ItemRarity.UNCOMMON, null,
                "objects/key.png", null, null, DirectionalDepth.ALWAYS_ABOVE, 0,
                0, 0, 0, 0, 0, 0, 0, false, false, false,
                0, 0, 20, true
        ));
        register(new ItemDefinition(
                "bronze_coin", "Gold Coin", "Realm currency.",
                ItemType.CURRENCY, ItemRarity.COMMON, null,
                "objects/coin_bronze.png", null, null, DirectionalDepth.ALWAYS_ABOVE, 0,
                0, 0, 0, 0, 0, 0, 0, false, false, false,
                0, 0, 1, true
        ));
    }

    private ItemRegistry() {
    }

    private static ItemDefinition equip(
            String id, String name, String desc, ItemRarity rarity, EquipmentSlot slot,
            String iconPath, String paperdollPath, DirectionalDepth depth, int zOrder,
            int atk, int def, int hp, int mp, int crit, int spdPct,
            int range, boolean reqAmmo, boolean burn, boolean slow, int value, boolean stackable
    ) {
        return new ItemDefinition(
                id, name, desc, ItemType.EQUIPMENT, rarity, slot,
                iconPath, paperdollPath, null, depth, zOrder,
                atk, def, hp, mp, crit, spdPct,
                range, reqAmmo, burn, slow,
                0, 0, value, stackable
        );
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
