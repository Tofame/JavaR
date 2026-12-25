package com.javar.systems;

import com.javar.components.CharacterClass;
import com.javar.components.Collider;
import com.javar.components.CombatState;
import com.javar.components.ConditionInstance;
import com.javar.components.Faction;
import com.javar.components.Identity;
import com.javar.components.PlayerTag;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.Camera;
import com.javar.engine.GameConfig;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.engine.SoundId;

import java.awt.Color;

/**
 * Resolves melee attacks, class skills, directional slash visuals, hit flashes, and camera shake.
 */
public final class CombatSystem implements GameSystem {

    private boolean subscribed = false;

    @Override
    public void update(World world, double dt) {
        if (!subscribed) {
            subscribed = true;
            world.events().subscribe(GameplayEvents.AttackRequestEvent.class, e -> handleMeleeAttack(world, e.attackerId()));
            world.events().subscribe(GameplayEvents.SkillRequestEvent.class, e -> handleClassSkill(world, e.casterId()));
        }

        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING) {
            return;
        }

        world.forEach(CombatState.class, (id, combat) -> {
            if (combat.attackCooldown > 0) {
                combat.attackCooldown = Math.max(0, combat.attackCooldown - dt);
            }
            if (combat.skillCooldown > 0) {
                combat.skillCooldown = Math.max(0, combat.skillCooldown - dt);
            }
            if (combat.invulnerableTimer > 0) {
                combat.invulnerableTimer = Math.max(0, combat.invulnerableTimer - dt);
            }
            if (combat.hitFlashTimer > 0) {
                combat.hitFlashTimer = Math.max(0, combat.hitFlashTimer - dt);
            }
        });
    }

    private void handleMeleeAttack(World world, int attackerId) {
        if (!world.isAlive(attackerId)) {
            return;
        }
        Transform tr = world.get(attackerId, Transform.class);
        Stats atkStats = world.get(attackerId, Stats.class);
        CombatState combat = world.get(attackerId, CombatState.class);
        Identity atkIdentity = world.get(attackerId, Identity.class);
        if (tr == null || atkStats == null || combat == null || atkIdentity == null) {
            return;
        }
        if (combat.attackCooldown > 0) {
            return;
        }

        combat.attackCooldown = atkStats.attackInterval;

        // Directional weapon slash effect (1=UP, 2=RIGHT, 3=DOWN, 4=LEFT)
        int slashEffectId = switch (tr.facing) {
            case UP -> 1;
            case RIGHT -> 2;
            case DOWN -> 3;
            case LEFT -> 4;
        };
        double slashX = tr.x + tr.facing.dx() * (GameConfig.TILE_SIZE * 0.55);
        double slashY = tr.y + tr.facing.dy() * (GameConfig.TILE_SIZE * 0.55);
        if (atkIdentity.faction == Faction.PLAYER) {
            EntitySpawners.spawnEffect(world, slashEffectId, slashX, slashY, 1, 0, 0);
        }

        double hitBoxX = slashX;
        double hitBoxY = slashY;
        double hitBoxW = GameConfig.TILE_SIZE * 0.85;
        double hitBoxH = GameConfig.TILE_SIZE * 0.85;

        final boolean[] hitAny = {false};
        world.forEach(Stats.class, Transform.class, Collider.class, (targetId, targetStats, targetTr, targetCol) -> {
            if (targetId == attackerId) {
                return;
            }
            Identity targetIdComp = world.get(targetId, Identity.class);
            if (targetIdComp == null || !areHostile(atkIdentity.faction, targetIdComp.faction)) {
                return;
            }
            if (Collider.intersectsBox(targetTr.x, targetTr.y, targetCol, hitBoxX, hitBoxY, hitBoxW, hitBoxH)) {
                applyHit(world, attackerId, targetId, atkStats.effectiveAttack(), false);
                hitAny[0] = true;
            }
        });

        if (hitAny[0]) {
            world.events().emit(new GameplayEvents.SoundEvent(
                    atkIdentity.faction == Faction.PLAYER ? SoundId.SFX_HIT_MONSTER : SoundId.SFX_RECEIVE_DAMAGE
            ));
        }
    }

    private void handleClassSkill(World world, int casterId) {
        if (!world.isAlive(casterId)) {
            return;
        }
        PlayerTag playerTag = world.get(casterId, PlayerTag.class);
        Transform tr = world.get(casterId, Transform.class);
        Stats stats = world.get(casterId, Stats.class);
        CombatState combat = world.get(casterId, CombatState.class);
        if (playerTag == null || tr == null || stats == null || combat == null) {
            return;
        }

        CharacterClass cls = playerTag.characterClass;
        if (combat.skillCooldown > 0) {
            EntitySpawners.spawnFloatingText(world, "Cooldown!", new Color(210, 210, 210), tr.x + 10, tr.y - 10);
            return;
        }
        if (!stats.spendMana(cls.skillManaCost)) {
            EntitySpawners.spawnFloatingText(world, "No Mana!", new Color(100, 160, 255), tr.x + 10, tr.y - 10);
            world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_BLOCKED));
            return;
        }

        combat.skillCooldown = cls.skillCooldown;
        EntitySpawners.spawnFloatingText(world, cls.skillName + "!", new Color(255, 220, 90), tr.x, tr.y - 18);

        double radius = switch (cls) {
            case WARRIOR -> 130.0;
            case ROGUE -> 105.0;
            case SORCERER -> 175.0;
        };
        int skillPower = switch (cls) {
            case WARRIOR -> (int) Math.round(stats.effectiveAttack() * 1.8);
            case ROGUE -> (int) Math.round(stats.effectiveAttack() * 2.1);
            case SORCERER -> (int) Math.round(stats.effectiveAttack() * 1.6 + 14);
        };

        if (cls == CharacterClass.ROGUE) {
            EntitySpawners.addCondition(world, casterId, ConditionInstance.haste(35, 4.0));
        }

        // Visual flair around caster
        int fxId = cls == CharacterClass.SORCERER ? 0 : 5;
        EntitySpawners.spawnEffect(world, fxId, tr.x, tr.y, 1, 0, 0);
        world.events().emit(new GameplayEvents.SoundEvent(
                cls == CharacterClass.SORCERER ? SoundId.SFX_BURNING : SoundId.SFX_PARRY
        ));

        world.forEach(Stats.class, Transform.class, Identity.class, (targetId, targetStats, targetTr, targetIdComp) -> {
            if (targetId == casterId || targetIdComp.faction != Faction.MONSTER) {
                return;
            }
            double dist = Math.hypot(targetTr.x - tr.x, targetTr.y - tr.y);
            if (dist <= radius) {
                applyHit(world, casterId, targetId, skillPower, true);
                if (cls == CharacterClass.SORCERER) {
                    EntitySpawners.addCondition(world, targetId, ConditionInstance.fire(8, 1.5, 4.5));
                }
            }
        });
    }

    private void applyHit(World world, int attackerId, int targetId, int rawAttack, boolean critical) {
        Stats targetStats = world.require(targetId, Stats.class);
        CombatState targetCombat = world.get(targetId, CombatState.class);
        Transform targetTr = world.require(targetId, Transform.class);
        Identity targetIdComp = world.get(targetId, Identity.class);

        if (targetCombat != null && targetCombat.invulnerableTimer > 0) {
            return;
        }

        int mitigated = Math.max(1, rawAttack - targetStats.effectiveDefense() / 2);
        int dealt = targetStats.applyDamage(mitigated);

        if (targetCombat != null) {
            targetCombat.hitFlashTimer = 0.16;
            targetCombat.invulnerableTimer = targetIdComp != null && targetIdComp.faction == Faction.PLAYER ? 0.55 : 0.15;
        }

        Color popupColor = (targetIdComp != null && targetIdComp.faction == Faction.PLAYER)
                ? new Color(255, 75, 75)
                : (critical ? new Color(255, 200, 60) : Color.WHITE);
        EntitySpawners.spawnFloatingText(world, "-" + dealt, popupColor, targetTr.x + 18, targetTr.y - 6);

        Camera camera = world.getResource(Camera.class);
        if (camera != null) {
            camera.addShake(0.14, critical ? 6.0 : 3.5);
        }
    }

    private static boolean areHostile(Faction a, Faction b) {
        return (a == Faction.PLAYER && b == Faction.MONSTER)
                || (a == Faction.MONSTER && b == Faction.PLAYER);
    }
}
