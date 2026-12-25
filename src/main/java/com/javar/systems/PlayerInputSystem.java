package com.javar.systems;

import com.javar.appearance.Direction;
import com.javar.components.ConditionSet;
import com.javar.components.Inventory;
import com.javar.components.PlayerTag;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.Velocity;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.GameState;
import com.javar.engine.InputState;
import com.javar.engine.SessionState;
import com.javar.engine.SoundId;
import com.javar.items.ItemInstance;

import java.awt.Color;
import java.awt.event.KeyEvent;

/**
 * Translates keyboard {@link InputState} into player velocity, facing direction,
 * combat actions, and quick-consumable usage.
 */
public final class PlayerInputSystem implements GameSystem {

    @Override
    public void update(World world, double dt) {
        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING) {
            return;
        }
        InputState input = world.requireResource(InputState.class);
        int playerId = session.playerEntityId;
        if (!world.isAlive(playerId) || !world.has(playerId, PlayerTag.class)) {
            return;
        }

        Transform transform = world.require(playerId, Transform.class);
        Velocity velocity = world.require(playerId, Velocity.class);
        ConditionSet conditions = world.get(playerId, ConditionSet.class);

        boolean locked = conditions != null && (conditions.movementLocked || conditions.stunned);
        if (locked) {
            velocity.vx = 0;
            velocity.vy = 0;
            return;
        }

        double dx = 0;
        double dy = 0;
        if (input.isMoveUp()) {
            dy -= 1;
            transform.facing = Direction.UP;
        }
        if (input.isMoveDown()) {
            dy += 1;
            transform.facing = Direction.DOWN;
        }
        if (input.isMoveLeft()) {
            dx -= 1;
            transform.facing = Direction.LEFT;
        }
        if (input.isMoveRight()) {
            dx += 1;
            transform.facing = Direction.RIGHT;
        }

        if (dx != 0 && dy != 0) {
            double invLen = 1.0 / Math.sqrt(dx * dx + dy * dy);
            dx *= invLen;
            dy *= invLen;
        }

        double speed = velocity.effectiveSpeed();
        velocity.vx = dx * speed;
        velocity.vy = dy * speed;

        if (input.consumePressed(KeyEvent.VK_R) || input.consumePressed(KeyEvent.VK_SPACE)) {
            world.events().emit(new GameplayEvents.AttackRequestEvent(playerId));
        }
        if (input.consumePressed(KeyEvent.VK_Q)) {
            world.events().emit(new GameplayEvents.SkillRequestEvent(playerId));
        }
        if (input.consumePressed(KeyEvent.VK_ENTER) || input.consumePressed(KeyEvent.VK_E)) {
            world.events().emit(new GameplayEvents.InteractRequestEvent(playerId));
        }
        if (input.consumePressed(KeyEvent.VK_H)) {
            useQuickConsumable(world, playerId, "health_potion");
        }
        if (input.consumePressed(KeyEvent.VK_F)) {
            useQuickConsumable(world, playerId, "mana_crystal");
        }
    }

    private void useQuickConsumable(World world, int playerId, String itemId) {
        Stats stats = world.get(playerId, Stats.class);
        Transform tr = world.get(playerId, Transform.class);
        if (stats == null || tr == null) {
            return;
        }
        com.javar.items.ItemDefinition def = com.javar.items.ItemRegistry.get(itemId);
        if (EntitySpawners.countPlayerItem(world, playerId, itemId) <= 0) {
            return;
        }
        int healed = stats.heal(def.healAmount());
        int mana = stats.restoreMana(def.manaRestore());
        if (healed > 0 || mana > 0) {
            EntitySpawners.consumePlayerItem(world, playerId, itemId);
            if (healed > 0) {
                EntitySpawners.spawnFloatingText(world, "+" + healed + " HP", new Color(80, 235, 110), tr.x + 20, tr.y);
            }
            if (mana > 0) {
                EntitySpawners.spawnFloatingText(world, "+" + mana + " MP", new Color(90, 165, 255), tr.x + 20, tr.y - 16);
            }
            world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_POWERUP));
        }
    }
}
