package com.javar.world;

import com.javar.appearance.Direction;
import com.javar.appearance.OutfitColors;
import com.javar.components.AiBrain;
import com.javar.components.Appearance;
import com.javar.components.CharacterClass;
import com.javar.components.Collider;
import com.javar.components.CombatState;
import com.javar.components.ConditionSet;
import com.javar.components.Dialogue;
import com.javar.components.Equipment;
import com.javar.components.Faction;
import com.javar.components.Identity;
import com.javar.components.Inventory;
import com.javar.components.PlayerTag;
import com.javar.components.SpriteVisual;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.Velocity;
import com.javar.components.WorldObjectTag;
import com.javar.ecs.World;
import com.javar.engine.Camera;
import com.javar.engine.GameConfig;
import com.javar.engine.SessionState;
import com.javar.items.ItemInstance;
import com.javar.items.ItemRegistry;
import com.javar.systems.EntitySpawners;
import com.javar.systems.SpawnSystem;

/**
 * Factory populating an ECS {@link World} with the player, NPCs, monsters, interactive objects, and triggers.
 */
public final class WorldFactory {

    private WorldFactory() {
    }

    public static int populateWorld(
            World world,
            String playerName,
            CharacterClass characterClass,
            int bodyIndex,
            int hairIndex,
            int clothIndex,
            int legsIndex,
            OutfitColors outfitColors
    ) {
        world.clearEntities();
        SessionState session = world.requireResource(SessionState.class);
        session.triggers.clear();
        session.spawnZones.clear();
        session.canTriggerEvent = true;

        int playerId = spawnPlayer(world, playerName, characterClass, bodyIndex, hairIndex, clothIndex, legsIndex, outfitColors);
        session.playerEntityId = playerId;

        // Snap camera immediately to player spawn
        Camera camera = world.getResource(Camera.class);
        TileMap tileMap = world.getResource(TileMap.class);
        if (camera != null && tileMap != null) {
            Transform pTr = world.require(playerId, Transform.class);
            camera.x = Math.max(0, Math.min(tileMap.pixelWidth() - GameConfig.SCREEN_WIDTH,
                    pTr.x + GameConfig.TILE_SIZE * 0.5 - GameConfig.SCREEN_WIDTH * 0.5));
            camera.y = Math.max(0, Math.min(tileMap.pixelHeight() - GameConfig.SCREEN_HEIGHT,
                    pTr.y + GameConfig.TILE_SIZE * 0.5 - GameConfig.SCREEN_HEIGHT * 0.5));
        }

        // NPCs
        spawnNpc(world, "Old Guardian", "characters/HugeBandit.png", 15, 21,
                "Welcome to JavaR 2.0, adventurer!\nDrag window titlebars to float or dock them on the right.",
                "Click a monster (or press Tab) to target-lock & auto-attack.\nUse F1-F6 for spells/potions, or Right-Click slots to rebind!",
                "Beware the wilds: Wolves prowl the west, Bandits camp to the east,\nand Fenrir the Bloodmoon Werewolf Boss lurks far southeast (42, 42)!");

        // Region-based Spawn Zones (automatically respawn slain monsters!)
        session.spawnZones.add(new SpawnZone("slime_emerald", "emerald_slime", 20, 26, 3, 3, 12.0));
        session.spawnZones.add(new SpawnZone("slime_venom", "venom_slime", 26, 24, 3, 2, 15.0));
        session.spawnZones.add(new SpawnZone("slime_magma", "magma_slime", 30, 20, 3, 2, 18.0));

        session.spawnZones.add(new SpawnZone("wolf_north", "timber_wolf", 11, 14, 3, 3, 18.0));
        session.spawnZones.add(new SpawnZone("wolf_west", "timber_wolf", 10, 29, 3, 2, 18.0));
        session.spawnZones.add(new SpawnZone("dire_wolves", "dire_wolf", 8, 36, 3, 2, 24.0));

        session.spawnZones.add(new SpawnZone("bandit_melee", "bandit_cutthroat", 34, 15, 3, 3, 22.0));
        session.spawnZones.add(new SpawnZone("bandit_archers", "bandit_archer", 36, 19, 3, 2, 22.0));

        // Far Southeast Bloodmoon Lair: Alpha Werewolf Boss (1,250 HP) + Dire Wolf bodyguards
        session.spawnZones.add(new SpawnZone("boss_guards", "dire_wolf", 40, 41, 2, 2, 45.0));
        session.spawnZones.add(new SpawnZone("werewolf_lair", "werewolf_boss", 42, 42, 1, 1, 90.0));

        SpawnSystem.populateInitialSpawns(world, session);

        // Interactive Objects
        spawnDoor(world, 26, 18);
        spawnDoor(world, 24, 18);
        spawnDoor(world, 22, 18);

        spawnChest(world, 18, 20, "iron_key", 1);
        spawnChest(world, 21, 16, "elven_longbow", 1);
        spawnChest(world, 28, 22, "sapphire_shield", 1);
        spawnChest(world, 17, 23, "flaming_arrows", 25);

        spawnPortal(world, 13, 17, 37, 10);

        // Tile Triggers
        session.triggers.add(new WorldTrigger(27, 16, Direction.RIGHT, false, false, WorldTrigger.Kind.TELEPORT, 37, 10));
        session.triggers.add(new WorldTrigger(23, 16, null, false, false, WorldTrigger.Kind.DAMAGE_PIT, 0, 0));
        session.triggers.add(new WorldTrigger(23, 12, Direction.UP, true, true, WorldTrigger.Kind.HEALING_POOL, 0, 0));

        return playerId;
    }

    private static int spawnPlayer(
            World world,
            String name,
            CharacterClass cls,
            int bodyIdx,
            int hairIdx,
            int clothIdx,
            int legsIdx,
            OutfitColors colors
    ) {
        int id = world.createEntity();
        double spawnX = 21 * GameConfig.TILE_SIZE;
        double spawnY = 21 * GameConfig.TILE_SIZE;

        world.add(id, new PlayerTag(cls));
        world.add(id, new Identity(name, Faction.PLAYER, true, true, true));
        world.add(id, new Transform(spawnX, spawnY, Direction.DOWN));
        world.add(id, new Velocity(cls.baseSpeed));
        world.add(id, new Collider(16, 24, 28, 32, true));
        world.add(id, new Stats(cls.baseHp, cls.baseMana, cls.baseAttack, cls.baseDefense, 0.35));
        world.add(id, new CombatState());
        world.add(id, new ConditionSet());
        world.add(id, new SpriteVisual("", true));
        world.add(id, new Appearance(bodyIdx, hairIdx, clothIdx, legsIdx, colors));

        Equipment equip = world.add(id, new Equipment());
        Inventory inv = world.add(id, new Inventory(24, 50));

        // Every class wears a real 12-slot Explorer's Pack container (with a nested Supply Pouch inside!)
        ItemInstance mainPack = new ItemInstance(ItemRegistry.get("traveler_pack"));
        ItemInstance nestedPouch = new ItemInstance(ItemRegistry.get("leather_pouch"));
        nestedPouch.addToContainer(new ItemInstance(ItemRegistry.get("health_potion"), 2));
        nestedPouch.addToContainer(new ItemInstance(ItemRegistry.get("mana_crystal"), 2));
        equip.equip(mainPack);

        // Grant class-appropriate starting gear across doll slots + inside the real Backpack container
        switch (cls) {
            case WARRIOR -> {
                equip.equip(new ItemInstance(ItemRegistry.get("knight_plate")));
                equip.equip(new ItemInstance(ItemRegistry.get("iron_helm")));
                equip.equip(new ItemInstance(ItemRegistry.get("battle_axe")));
                equip.equip(new ItemInstance(ItemRegistry.get("wooden_shield")));
                equip.equip(new ItemInstance(ItemRegistry.get("leather_greaves")));
                mainPack.addToContainer(new ItemInstance(ItemRegistry.get("vitality_amulet")));
            }
            case ROGUE -> {
                equip.equip(new ItemInstance(ItemRegistry.get("ranger_armor")));
                equip.equip(new ItemInstance(ItemRegistry.get("iron_dagger_rh")));
                equip.equip(new ItemInstance(ItemRegistry.get("offhand_dagger")));
                equip.equip(new ItemInstance(ItemRegistry.get("swift_boots")));
                equip.equip(new ItemInstance(ItemRegistry.get("hunters_ring")));
                mainPack.addToContainer(new ItemInstance(ItemRegistry.get("recurve_bow")));
                mainPack.addToContainer(new ItemInstance(ItemRegistry.get("steel_arrows"), 30));
            }
            case SORCERER -> {
                equip.equip(new ItemInstance(ItemRegistry.get("arcane_robe")));
                equip.equip(new ItemInstance(ItemRegistry.get("ember_staff")));
                equip.equip(new ItemInstance(ItemRegistry.get("vitality_amulet")));
                mainPack.addToContainer(new ItemInstance(ItemRegistry.get("sapphire_shield")));
                mainPack.addToContainer(new ItemInstance(ItemRegistry.get("mana_crystal"), 3));
            }
            case BOWMAN -> {
                equip.equip(new ItemInstance(ItemRegistry.get("ranger_armor")));
                equip.equip(new ItemInstance(ItemRegistry.get("recurve_bow")));
                equip.equip(new ItemInstance(ItemRegistry.get("steel_arrows"), 60));
                equip.equip(new ItemInstance(ItemRegistry.get("swift_boots")));
                equip.equip(new ItemInstance(ItemRegistry.get("hunters_ring")));
                mainPack.addToContainer(new ItemInstance(ItemRegistry.get("flaming_arrows"), 25));
                mainPack.addToContainer(new ItemInstance(ItemRegistry.get("frost_arrows"), 25));
                mainPack.addToContainer(new ItemInstance(ItemRegistry.get("elven_longbow")));
            }
        }
        mainPack.addToContainer(new ItemInstance(ItemRegistry.get("health_potion"), 3));
        mainPack.addToContainer(new ItemInstance(ItemRegistry.get("mana_crystal"), 2));
        mainPack.addToContainer(nestedPouch);

        // Open main backpack by default in the right sidebar
        SessionState session = world.getResource(SessionState.class);
        if (session != null) {
            session.openContainerStack.clear();
            session.openContainerStack.push(mainPack);
            session.backpackPanelOpen = true;
        }

        EntitySpawners.syncEquipment(world, id);
        return id;
    }

    private static int spawnNpc(World world, String name, String sheetPath, int col, int row, String... dialogues) {
        int id = world.createEntity();
        double x = col * GameConfig.TILE_SIZE;
        double y = row * GameConfig.TILE_SIZE;

        world.add(id, new Identity(name, Faction.NPC, true, false, false));
        world.add(id, new Transform(x, y, Direction.DOWN));
        world.add(id, new Velocity(75.0));
        world.add(id, new Collider(12, 24, 40, 32, true));
        SpriteVisual vis = world.add(id, new SpriteVisual(sheetPath, true));
        vis.offsetY = -20;
        world.add(id, new AiBrain(AiBrain.Behavior.WANDER, x, y, 0, 180));
        world.add(id, new Dialogue(dialogues));
        return id;
    }

    private static int spawnDoor(World world, int col, int row) {
        int id = world.createEntity();
        world.add(id, new Identity("Door", Faction.OBJECT, false, false, false));
        world.add(id, new Transform(col * GameConfig.TILE_SIZE, row * GameConfig.TILE_SIZE, Direction.DOWN));
        world.add(id, new Collider(0, 16, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE - 16, true));
        SpriteVisual vis = world.add(id, new SpriteVisual("objects/door.png", false));
        vis.forcedWidth = GameConfig.TILE_SIZE;
        vis.forcedHeight = GameConfig.TILE_SIZE;
        world.add(id, new WorldObjectTag(WorldObjectTag.Kind.DOOR));
        return id;
    }

    private static int spawnChest(World world, int col, int row, String lootId, int qty) {
        int id = world.createEntity();
        world.add(id, new Identity("Chest", Faction.OBJECT, true, false, false));
        world.add(id, new Transform(col * GameConfig.TILE_SIZE, row * GameConfig.TILE_SIZE, Direction.DOWN));
        world.add(id, new Collider(8, 16, GameConfig.TILE_SIZE - 16, GameConfig.TILE_SIZE - 20, true));
        SpriteVisual vis = world.add(id, new SpriteVisual("objects/chest.png", false));
        vis.forcedWidth = GameConfig.TILE_SIZE;
        vis.forcedHeight = GameConfig.TILE_SIZE;
        WorldObjectTag tag = world.add(id, new WorldObjectTag(WorldObjectTag.Kind.CHEST));
        tag.lootItemId = lootId;
        tag.lootQuantity = qty;
        return id;
    }

    private static int spawnPortal(World world, int col, int row, int targetCol, int targetRow) {
        int id = world.createEntity();
        world.add(id, new Identity("Ancient Gate", Faction.OBJECT, true, false, false));
        world.add(id, new Transform(col * GameConfig.TILE_SIZE, row * GameConfig.TILE_SIZE, Direction.DOWN));
        world.add(id, new Collider(0, 0, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE, true));
        SpriteVisual vis = world.add(id, new SpriteVisual("objects/hugeGatePortal.png", false));
        vis.offsetX = -3 * GameConfig.TILE_SIZE;
        vis.offsetY = -3 * GameConfig.TILE_SIZE;
        WorldObjectTag tag = world.add(id, new WorldObjectTag(WorldObjectTag.Kind.PORTAL));
        tag.portalTargetCol = targetCol;
        tag.portalTargetRow = targetRow;
        return id;
    }
}
