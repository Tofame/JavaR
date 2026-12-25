package com.javar.systems;

import com.javar.appearance.Direction;
import com.javar.components.AiBrain;
import com.javar.components.CombatState;
import com.javar.components.ConditionSet;
import com.javar.components.Transform;
import com.javar.components.Velocity;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Drives NPC wandering and Monster aggro/chase/attack/leash behaviors.
 */
public final class AiSystem implements GameSystem {

    private static final Direction[] DIRS = Direction.values();

    @Override
    public void update(World world, double dt) {
        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING) {
            return;
        }

        Transform playerTr = world.get(session.playerEntityId, Transform.class);

        world.forEach(AiBrain.class, Transform.class, Velocity.class, (entityId, brain, tr, vel) -> {
            ConditionSet conds = world.get(entityId, ConditionSet.class);
            if (conds != null && (conds.movementLocked || conds.stunned)) {
                vel.vx = 0;
                vel.vy = 0;
                return;
            }

            if (brain.behavior == AiBrain.Behavior.IDLE) {
                vel.vx = 0;
                vel.vy = 0;
                return;
            }

            if (brain.behavior == AiBrain.Behavior.CHASE_AND_ATTACK && playerTr != null) {
                double dxToPlayer = playerTr.x - tr.x;
                double dyToPlayer = playerTr.y - tr.y;
                double distToPlayer = Math.hypot(dxToPlayer, dyToPlayer);
                double distFromHome = Math.hypot(tr.x - brain.homeX, tr.y - brain.homeY);

                CombatState combat = world.get(entityId, CombatState.class);
                double attackReach = combat != null ? combat.attackRange : 50.0;

                if (distToPlayer <= brain.aggroRange && distFromHome <= brain.leashRange) {
                    tr.facing = dominantDirection(dxToPlayer, dyToPlayer);
                    if (distToPlayer <= attackReach) {
                        vel.vx = 0;
                        vel.vy = 0;
                        if (combat != null && combat.attackCooldown <= 0) {
                            world.events().emit(new GameplayEvents.AttackRequestEvent(entityId));
                        }
                    } else {
                        double speed = vel.effectiveSpeed();
                        vel.vx = (dxToPlayer / distToPlayer) * speed;
                        vel.vy = (dyToPlayer / distToPlayer) * speed;
                    }
                    return;
                } else if (distFromHome > brain.leashRange * 0.85) {
                    // Return toward home
                    double hx = brain.homeX - tr.x;
                    double hy = brain.homeY - tr.y;
                    double hDist = Math.hypot(hx, hy);
                    if (hDist > 8) {
                        double speed = vel.effectiveSpeed();
                        vel.vx = (hx / hDist) * speed;
                        vel.vy = (hy / hDist) * speed;
                        tr.facing = dominantDirection(hx, hy);
                        return;
                    }
                }
            }

            // Default wander behavior
            brain.decisionTimer -= dt;
            if (brain.decisionTimer <= 0) {
                ThreadLocalRandom rng = ThreadLocalRandom.current();
                brain.decisionTimer = 1.4 + rng.nextDouble(1.8);
                brain.moving = rng.nextDouble() < 0.65;
                brain.currentDir = DIRS[rng.nextInt(DIRS.length)];
            }

            if (brain.moving) {
                double speed = vel.effectiveSpeed() * 0.6;
                vel.vx = brain.currentDir.dx() * speed;
                vel.vy = brain.currentDir.dy() * speed;
                tr.facing = brain.currentDir;
            } else {
                vel.vx = 0;
                vel.vy = 0;
            }
        });
    }

    private static Direction dominantDirection(double dx, double dy) {
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx >= 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return dy >= 0 ? Direction.DOWN : Direction.UP;
    }
}
