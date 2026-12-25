package com.javar.systems;

import com.javar.components.ConditionInstance;
import com.javar.components.ConditionSet;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.Velocity;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;

import java.awt.Color;

/**
 * Processes periodic DoTs/HoTs and stat/movement modifiers on entities with {@link ConditionSet}.
 */
public final class ConditionSystem implements GameSystem {

    @Override
    public void update(World world, double dt) {
        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING) {
            return;
        }

        world.forEach(ConditionSet.class, (entityId, set) -> {
            Stats stats = world.get(entityId, Stats.class);
            Velocity vel = world.get(entityId, Velocity.class);
            Transform tr = world.get(entityId, Transform.class);

            int buffMaxHp = 0;
            int buffMaxMp = 0;
            double speedMult = 1.0;
            boolean locked = false;
            boolean stunned = false;

            for (int i = set.active.size() - 1; i >= 0; i--) {
                ConditionInstance c = set.active.get(i);

                if (!c.infinite) {
                    c.remainingDuration -= dt;
                    if (c.remainingDuration <= 0) {
                        set.active.remove(i);
                        continue;
                    }
                }

                if (c.isPeriodic()) {
                    c.tickAccumulator += dt;
                    if (c.tickAccumulator >= c.tickInterval) {
                        c.tickAccumulator -= c.tickInterval;
                        applyPeriodicTick(world, c, stats, tr);
                    }
                } else {
                    switch (c.type) {
                        case INCREASE_MAX_HEALTH -> buffMaxHp += c.value;
                        case INCREASE_MAX_MANA -> buffMaxMp += c.value;
                        case HASTE -> speedMult *= (1.0 + c.value / 100.0);
                        case PARALYZE -> speedMult *= Math.max(0.2, 1.0 - c.value / 100.0);
                        case NO_MOVE -> locked = true;
                        case STUN -> {
                            locked = true;
                            stunned = true;
                        }
                        default -> {
                        }
                    }
                }
            }

            set.movementLocked = locked;
            set.stunned = stunned;

            if (stats != null) {
                stats.buffMaxHealth = buffMaxHp;
                stats.buffMaxMana = buffMaxMp;
                stats.clampVitals();
            }
            if (vel != null) {
                double equipMult = stats != null ? stats.equipSpeedMultiplier() : 1.0;
                vel.speedMultiplier = speedMult * equipMult;
            }
        });
    }

    private void applyPeriodicTick(World world, ConditionInstance c, Stats stats, Transform tr) {
        if (stats == null) {
            return;
        }

        switch (c.type) {
            case REGEN_HEALTH -> {
                int healed = stats.heal(c.value);
                if (healed > 0 && tr != null) {
                    EntitySpawners.spawnFloatingText(world, "+" + healed, new Color(80, 235, 110), tr.x + 16, tr.y);
                }
            }
            case REGEN_PERCENT_HEALTH -> {
                int amount = (int) Math.round(stats.effectiveMaxHealth() * (c.value / 100.0));
                int healed = stats.heal(amount);
                if (healed > 0 && tr != null) {
                    EntitySpawners.spawnFloatingText(world, "+" + healed, new Color(80, 235, 110), tr.x + 16, tr.y);
                }
            }
            case REGEN_MANA -> stats.restoreMana(c.value);
            case REGEN_PERCENT_MANA -> {
                int amount = (int) Math.round(stats.effectiveMaxMana() * (c.value / 100.0));
                stats.restoreMana(amount);
            }
            case FIRE, POISON, BLEEDING, ENERGY, CURSED -> {
                int dmg = stats.applyDamage(c.value);
                if (tr != null) {
                    Color color = switch (c.type) {
                        case FIRE -> new Color(255, 120, 40);
                        case POISON -> new Color(90, 220, 70);
                        case BLEEDING -> new Color(220, 40, 60);
                        case ENERGY -> new Color(110, 190, 255);
                        default -> new Color(190, 90, 240);
                    };
                    EntitySpawners.spawnFloatingText(world, "-" + dmg, color, tr.x + 16, tr.y);
                    if (c.effectId >= 0) {
                        EntitySpawners.spawnEffect(world, c.effectId, tr.x, tr.y, 1, 0, 0);
                    }
                }
            }
            default -> {
            }
        }
    }
}
