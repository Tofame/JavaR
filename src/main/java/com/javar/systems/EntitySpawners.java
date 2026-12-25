package com.javar.systems;

import com.javar.appearance.Direction;
import com.javar.appearance.DirectionalDepth;
import com.javar.appearance.OutfitColors;
import com.javar.appearance.PaperdollLayer;
import com.javar.appearance.PaperdollSpec;
import com.javar.appearance.OutfitColorPalette;
import com.javar.components.Appearance;
import com.javar.components.ConditionInstance;
import com.javar.components.ConditionSet;
import com.javar.components.Equipment;
import com.javar.components.Faction;
import com.javar.components.FloatingText;
import com.javar.components.GroundItem;
import com.javar.components.Inventory;
import com.javar.components.Projectile;
import com.javar.components.SpellEffect;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.VisualEffect;
import com.javar.ecs.World;
import com.javar.engine.AssetManager;
import com.javar.engine.GameConfig;
import com.javar.items.ItemDefinition;
import com.javar.items.ItemInstance;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared ECS entity-spawning and equipment/paperdoll synchronization helpers.
 */
public final class EntitySpawners {

    private EntitySpawners() {
    }

    public static int spawnEffect(World world, int effectId, double worldX, double worldY, int layer, int offsetX, int offsetY) {
        AssetManager assets = world.getResource(AssetManager.class);
        int frameCount = 4;
        if (assets != null) {
            BufferedImage[] frames = assets.getEffectFrames(effectId);
            if (frames != null && frames.length > 0) {
                frameCount = frames.length;
            }
        }
        double frameInterval = 0.07;
        double duration = frameCount * frameInterval;

        int id = world.createEntity();
        world.add(id, new Transform(worldX, worldY, Direction.DOWN));
        world.add(id, new VisualEffect(effectId, frameInterval, duration, layer, offsetX, offsetY));
        return id;
    }

    public static int spawnGroundItem(World world, ItemInstance item, double worldX, double worldY) {
        int id = world.createEntity();
        world.add(id, new Transform(worldX, worldY, Direction.DOWN));
        world.add(id, new GroundItem(item));
        return id;
    }

    /**
     * Adds an item into the player's equipped Backpack container (or drops it on the ground if full/unequipped).
     */
    public static boolean givePlayerItem(World world, int playerId, ItemInstance item) {
        Equipment equip = world.get(playerId, Equipment.class);
        if (equip != null) {
            ItemInstance pack = equip.get(com.javar.items.EquipmentSlot.BACK);
            if (pack != null && pack.isContainer() && pack.addToContainer(item)) {
                return true;
            }
        }
        Inventory inv = world.get(playerId, Inventory.class);
        if (inv != null && inv.addItem(item)) {
            return true;
        }
        Transform tr = world.get(playerId, Transform.class);
        if (tr != null) {
            spawnGroundItem(world, item, tr.x + 16, tr.y + 16);
        }
        return false;
    }

    public static int countPlayerItem(World world, int playerId, String itemId) {
        int total = 0;
        Equipment equip = world.get(playerId, Equipment.class);
        if (equip != null) {
            ItemInstance pack = equip.get(com.javar.items.EquipmentSlot.BACK);
            if (pack != null && pack.isContainer()) {
                total += pack.countRecursive(itemId);
            }
        }
        Inventory inv = world.get(playerId, Inventory.class);
        if (inv != null) {
            ItemInstance found = inv.findById(itemId);
            if (found != null) {
                total += found.quantity();
            }
        }
        return total;
    }

    public static boolean consumePlayerItem(World world, int playerId, String itemId) {
        Equipment equip = world.get(playerId, Equipment.class);
        if (equip != null) {
            ItemInstance pack = equip.get(com.javar.items.EquipmentSlot.BACK);
            if (pack != null && pack.isContainer() && pack.consumeOneRecursive(itemId)) {
                return true;
            }
        }
        Inventory inv = world.get(playerId, Inventory.class);
        if (inv != null) {
            ItemInstance found = inv.findById(itemId);
            if (found != null) {
                return inv.consumeOne(found);
            }
        }
        return false;
    }

    public static int spawnFloatingText(World world, String text, Color color, double worldX, double worldY) {
        int id = world.createEntity();
        world.add(id, new Transform(worldX, worldY, Direction.DOWN));
        world.add(id, new FloatingText(text, color, 0.95, 42.0));
        return id;
    }

    public static int spawnSpellEffect(
            World world,
            SpellEffect.Kind kind,
            double worldX,
            double worldY,
            double duration,
            double maxRadius,
            Color primary,
            Color secondary,
            int followEntityId
    ) {
        int id = world.createEntity();
        world.add(id, new Transform(worldX, worldY, Direction.DOWN));
        world.add(id, new SpellEffect(kind, duration, maxRadius, primary, secondary, followEntityId));
        return id;
    }

    public static int spawnProjectile(
            World world,
            Projectile.Kind kind,
            int ownerId,
            Faction ownerFaction,
            double startX,
            double startY,
            double vx,
            double vy,
            double maxRange,
            int damage,
            boolean critical,
            boolean appliesBurn,
            boolean appliesSlow,
            boolean piercing
    ) {
        int id = world.createEntity();
        world.add(id, new Transform(startX, startY, Direction.DOWN));
        world.add(id, new Projectile(kind, ownerId, ownerFaction, vx, vy, maxRange, damage, critical, appliesBurn, appliesSlow, piercing));
        return id;
    }

    public static void addCondition(World world, int targetId, ConditionInstance condition) {
        ConditionSet set = world.get(targetId, ConditionSet.class);
        if (set == null) {
            set = world.add(targetId, new ConditionSet());
        }
        ConditionInstance existing = set.find(condition.type, condition.subId);
        if (existing != null) {
            // Refresh duration while keeping tick rhythm
            existing.remainingDuration = Math.max(existing.remainingDuration, condition.remainingDuration);
            return;
        }
        set.active.add(condition);
    }

    /**
     * Recomputes equipment stat bonuses and marks {@link Appearance} dirty so the paperdoll re-bakes.
     */
    public static void syncEquipment(World world, int entityId) {
        Equipment equip = world.get(entityId, Equipment.class);
        Stats stats = world.get(entityId, Stats.class);
        if (equip != null && stats != null) {
            int atk = 0;
            int def = 0;
            int hp = 0;
            int mp = 0;
            int crit = 0;
            int spdPct = 0;
            for (ItemInstance item : equip.all()) {
                ItemDefinition d = item.definition();
                atk += d.attackBonus();
                def += d.defenseBonus();
                hp += d.maxHealthBonus();
                mp += d.maxManaBonus();
                crit += d.critChanceBonus();
                spdPct += d.moveSpeedBonusPct();
            }
            stats.equipAttack = atk;
            stats.equipDefense = def;
            stats.equipMaxHealth = hp;
            stats.equipMaxMana = mp;
            stats.equipCritChance = crit;
            stats.equipSpeedBonusPct = spdPct;
            stats.clampVitals();
        }
        Appearance appearance = world.get(entityId, Appearance.class);
        if (appearance != null) {
            appearance.markDirty();
        }
    }

    /**
     * Builds the color-masked {@link PaperdollSpec} combining base outfit + all equipped paperdoll items.
     */
    public static PaperdollSpec buildPaperdollSpec(Appearance appearance, Equipment equipment, AssetManager assets, int scale) {
        List<String> bodies = assets.bodyParts();
        List<String> hairs = assets.hairParts();
        List<String> cloths = assets.clothParts();
        List<String> legs = assets.legsParts();

        String bodyPath = bodies.isEmpty() ? "" : bodies.get(Math.floorMod(appearance.bodyIndex, bodies.size()));
        String hairPath = hairs.isEmpty() ? "" : hairs.get(Math.floorMod(appearance.hairIndex, hairs.size()));
        String clothPath = cloths.isEmpty() ? "" : cloths.get(Math.floorMod(appearance.clothIndex, cloths.size()));
        String legsPath = legs.isEmpty() ? "" : legs.get(Math.floorMod(appearance.legsIndex, legs.size()));

        OutfitColors colors = appearance.colors;
        PaperdollLayer bodyLayer = new PaperdollLayer(
                bodyPath,
                null,
                DirectionalDepth.ALWAYS_BELOW,
                0,
                colors.skinColor(),
                null,
                true // preserve eyes on body sprite
        );

        List<PaperdollLayer> overlays = new ArrayList<>();
        if (!legsPath.isBlank()) {
            overlays.add(PaperdollLayer.simple(legsPath, DirectionalDepth.ALWAYS_ABOVE, 10, colors.secondaryColor()));
        }
        if (!clothPath.isBlank()) {
            overlays.add(PaperdollLayer.withAccent(clothPath, DirectionalDepth.ALWAYS_ABOVE, 15, colors.primaryColor(), colors.detailColor()));
        }
        if (!hairPath.isBlank()) {
            overlays.add(PaperdollLayer.simple(hairPath, DirectionalDepth.ALWAYS_ABOVE, 20, colors.headColor()));
        }

        if (equipment != null) {
            for (ItemInstance item : equipment.all()) {
                ItemDefinition def = item.definition();
                if (def.paperdollPath() == null || def.paperdollPath().isBlank()) {
                    continue;
                }
                Color primaryTint = item.dyeColorIndex() != OutfitColorPalette.ORIGINAL
                        ? OutfitColorPalette.get(item.dyeColorIndex())
                        : (def.slot() == com.javar.items.EquipmentSlot.BODY ? colors.primaryColor() : null);
                Color accentTint = def.slot() == com.javar.items.EquipmentSlot.BODY ? colors.detailColor() : null;

                overlays.add(new PaperdollLayer(
                        def.paperdollPath(),
                        def.maskPath(),
                        def.directionalDepth(),
                        def.paperdollZOrder(),
                        primaryTint,
                        accentTint,
                        false
                ));
            }
        }

        return new PaperdollSpec(bodyLayer, overlays, colors, scale);
    }

    public static BufferedImage resolveAppearanceSheet(Appearance appearance, Equipment equipment, AssetManager assets) {
        if (appearance.dirty || appearance.cachedSheet == null) {
            PaperdollSpec spec = buildPaperdollSpec(appearance, equipment, assets, GameConfig.SCALE);
            appearance.cachedSheet = assets.paperdollCompositor().compose(spec);
            appearance.dirty = false;
        }
        return appearance.cachedSheet;
    }
}
