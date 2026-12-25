package com.javar.systems;

import com.javar.appearance.Direction;
import com.javar.components.ConditionSet;
import com.javar.components.PlayerTag;
import com.javar.components.Transform;
import com.javar.components.Velocity;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.GameState;
import com.javar.engine.InputState;
import com.javar.engine.SessionState;

import java.awt.event.KeyEvent;

/**
 * Translates keyboard {@link InputState} into player movement and {@code Enter} interaction.
 * All combat spells and potions are driven by the customizable {@code ActionBar} and target-locked auto-attack.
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

        if (input.consumePressed(KeyEvent.VK_ENTER)) {
            world.events().emit(new GameplayEvents.InteractRequestEvent(playerId));
        }
    }
}
