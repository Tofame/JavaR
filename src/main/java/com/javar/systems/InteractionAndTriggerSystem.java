package com.javar.systems;

import com.javar.components.Collider;
import com.javar.components.ConditionInstance;
import com.javar.components.Dialogue;
import com.javar.components.Identity;
import com.javar.components.Inventory;
import com.javar.components.SpriteVisual;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.WorldObjectTag;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.GameConfig;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.engine.SoundId;
import com.javar.items.ItemDefinition;
import com.javar.items.ItemInstance;
import com.javar.items.ItemRegistry;
import com.javar.world.WorldTrigger;

import java.awt.Color;

/**
 * Handles player interactions with NPCs, chests, doors, portals, and tile-based {@link WorldTrigger}s.
 */
public final class InteractionAndTriggerSystem implements GameSystem {

    private boolean subscribed = false;

    @Override
    public void update(World world, double dt) {
        if (!subscribed) {
            subscribed = true;
            world.events().subscribe(GameplayEvents.InteractRequestEvent.class, e -> handleInteract(world, e.actorId()));
        }

        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING || !world.isAlive(session.playerEntityId)) {
            return;
        }

        Transform playerTr = world.require(session.playerEntityId, Transform.class);
        double distFromLast = Math.hypot(playerTr.x - session.lastTriggerX, playerTr.y - session.lastTriggerY);
        if (distFromLast > GameConfig.TILE_SIZE) {
            session.canTriggerEvent = true;
        }

        if (!session.canTriggerEvent) {
            return;
        }

        int playerCol = (int) Math.floor((playerTr.x + GameConfig.TILE_SIZE * 0.5) / GameConfig.TILE_SIZE);
        int playerRow = (int) Math.floor((playerTr.y + GameConfig.TILE_SIZE * 0.5) / GameConfig.TILE_SIZE);

        for (WorldTrigger trigger : session.triggers) {
            if (trigger.oneTime() && trigger.isTriggered()) {
                continue;
            }
            if (trigger.requireInteract()) {
                continue;
            }
            if (trigger.tileCol() == playerCol && trigger.tileRow() == playerRow) {
                if (trigger.requiredDirection() == null || trigger.requiredDirection() == playerTr.facing) {
                    executeTrigger(world, session, session.playerEntityId, trigger);
                    break;
                }
            }
        }
    }

    private void handleInteract(World world, int actorId) {
        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING || !world.isAlive(actorId)) {
            return;
        }

        Transform actorTr = world.require(actorId, Transform.class);
        double probeX = actorTr.x + actorTr.facing.dx() * 44;
        double probeY = actorTr.y + actorTr.facing.dy() * 44;

        // 1. Check interactive tile triggers first (e.g., healing pool)
        int probeCol = (int) Math.floor((probeX + GameConfig.TILE_SIZE * 0.5) / GameConfig.TILE_SIZE);
        int probeRow = (int) Math.floor((probeY + GameConfig.TILE_SIZE * 0.5) / GameConfig.TILE_SIZE);
        int selfCol = (int) Math.floor((actorTr.x + GameConfig.TILE_SIZE * 0.5) / GameConfig.TILE_SIZE);
        int selfRow = (int) Math.floor((actorTr.y + GameConfig.TILE_SIZE * 0.5) / GameConfig.TILE_SIZE);

        for (WorldTrigger trigger : session.triggers) {
            if (trigger.requireInteract() && !(trigger.oneTime() && trigger.isTriggered())) {
                boolean match = (trigger.tileCol() == probeCol && trigger.tileRow() == probeRow)
                        || (trigger.tileCol() == selfCol && trigger.tileRow() == selfRow);
                if (match && (trigger.requiredDirection() == null || trigger.requiredDirection() == actorTr.facing)) {
                    executeTrigger(world, session, actorId, trigger);
                    return;
                }
            }
        }

        // 2. Check nearby NPCs with Dialogue
        final int[] closestNpc = {-1};
        final double[] bestDist = {78.0};
        world.forEach(Dialogue.class, Transform.class, (npcId, dlg, tr) -> {
            if (npcId == actorId) {
                return;
            }
            double d = Math.hypot(tr.x - probeX, tr.y - probeY);
            if (d < bestDist[0]) {
                bestDist[0] = d;
                closestNpc[0] = npcId;
            }
        });

        if (closestNpc[0] != -1) {
            int npcId = closestNpc[0];
            Transform npcTr = world.require(npcId, Transform.class);
            Dialogue dlg = world.require(npcId, Dialogue.class);
            Identity identity = world.get(npcId, Identity.class);
            npcTr.facing = actorTr.facing.opposite();
            session.openDialogue(identity != null ? identity.name : "Stranger", dlg.nextLine());
            world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_SPEAK));
            return;
        }

        // 3. Check nearby WorldObjects (chests, doors, portals)
        final int[] closestObj = {-1};
        bestDist[0] = 84.0;
        world.forEach(WorldObjectTag.class, Transform.class, (objId, tag, tr) -> {
            double d = Math.hypot(tr.x - probeX, tr.y - probeY);
            if (d < bestDist[0]) {
                bestDist[0] = d;
                closestObj[0] = objId;
            }
        });

        if (closestObj[0] != -1) {
            interactWithObject(world, session, actorId, closestObj[0]);
        }
    }

    private void interactWithObject(World world, SessionState session, int actorId, int objId) {
        WorldObjectTag tag = world.require(objId, WorldObjectTag.class);
        Transform objTr = world.require(objId, Transform.class);
        Inventory inv = world.get(actorId, Inventory.class);

        switch (tag.kind) {
            case CHEST -> {
                if (tag.opened) {
                    session.openDialogue("Chest", "The chest is empty.");
                    return;
                }
                tag.opened = true;
                SpriteVisual vis = world.get(objId, SpriteVisual.class);
                if (vis != null) {
                    vis.sheetPath = "objects/chest_opened.png";
                }
                if (inv != null && tag.lootItemId != null) {
                    ItemDefinition def = ItemRegistry.get(tag.lootItemId);
                    inv.addItem(new ItemInstance(def, Math.max(1, tag.lootQuantity)));
                    session.openDialogue("Treasure Chest", "You opened the chest and found:\n" + def.name() + " x" + Math.max(1, tag.lootQuantity) + "!");
                    EntitySpawners.spawnFloatingText(world, "+" + def.name(), new Color(255, 215, 80), objTr.x, objTr.y);
                } else {
                    session.openDialogue("Treasure Chest", "You opened the chest!");
                }
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_FANFARE));
            }
            case DOOR -> {
                if (tag.opened) {
                    return;
                }
                ItemInstance key = inv != null ? inv.findById("iron_key") : null;
                if (key != null) {
                    inv.consumeOne(key);
                    tag.opened = true;
                    Collider col = world.get(objId, Collider.class);
                    if (col != null) {
                        col.solid = false;
                    }
                    world.destroyEntity(objId);
                    world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_DOOR_OPEN));
                    EntitySpawners.spawnFloatingText(world, "Unlocked!", new Color(255, 225, 110), objTr.x, objTr.y);
                } else {
                    session.openDialogue("Locked Door", "This door is locked. You need an Iron Key.");
                    world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_BLOCKED));
                }
            }
            case PORTAL -> {
                Transform actorTr = world.require(actorId, Transform.class);
                actorTr.x = tag.portalTargetCol * GameConfig.TILE_SIZE;
                actorTr.y = tag.portalTargetRow * GameConfig.TILE_SIZE;
                EntitySpawners.spawnEffect(world, 5, actorTr.x, actorTr.y, 1, 0, 0);
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_STAIRS));
                session.openDialogue("Ancient Gate", "The portal warps you across the realm!");
            }
            case PROP -> {
                // Non-interactive scenery
            }
        }
    }

    private void executeTrigger(World world, SessionState session, int playerId, WorldTrigger trigger) {
        Transform tr = world.require(playerId, Transform.class);
        Stats stats = world.require(playerId, Stats.class);

        session.lastTriggerX = tr.x;
        session.lastTriggerY = tr.y;
        session.canTriggerEvent = false;
        if (trigger.oneTime()) {
            trigger.markTriggered();
        }

        switch (trigger.kind()) {
            case TELEPORT -> {
                tr.x = trigger.targetCol() * GameConfig.TILE_SIZE;
                tr.y = trigger.targetRow() * GameConfig.TILE_SIZE;
                EntitySpawners.spawnEffect(world, 5, tr.x, tr.y, 1, 0, 0);
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_STAIRS));
                session.openDialogue("Arcane Sigil", "You step onto a hidden rune and teleport!");
            }
            case DAMAGE_PIT -> {
                int dmg = stats.applyDamage(12);
                EntitySpawners.addCondition(world, playerId, ConditionInstance.fire(8, 2.5, 8.0));
                EntitySpawners.spawnFloatingText(world, "-" + dmg + " BURN!", new Color(255, 110, 40), tr.x + 16, tr.y);
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_BURNING));
                session.openDialogue("Trap Pit", "You stumble into a scorching pit!\nYou are set ablaze!");
            }
            case HEALING_POOL -> {
                int healed = stats.heal(stats.effectiveMaxHealth());
                stats.restoreMana(stats.effectiveMaxMana());
                EntitySpawners.addCondition(world, playerId, ConditionInstance.increaseMaxHealth(50, 20.0));
                EntitySpawners.spawnEffect(world, 5, tr.x, tr.y, 1, 0, 0);
                EntitySpawners.spawnFloatingText(world, "+" + healed + " FULL HEAL", new Color(80, 240, 120), tr.x + 8, tr.y);
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_POWERUP));
                session.openDialogue("Wisla's Spring", "You drink from the sacred waters.\nHealth, Mana, and Vitality surge!");
            }
        }
    }
}
