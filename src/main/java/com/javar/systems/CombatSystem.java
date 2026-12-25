package com.javar.systems;

import com.javar.appearance.Direction;
import com.javar.components.CharacterClass;
import com.javar.components.Collider;
import com.javar.components.CombatState;
import com.javar.components.ConditionInstance;
import com.javar.components.Faction;
import com.javar.components.Identity;
import com.javar.components.PlayerTag;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.ecs.EntityId;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.Camera;
import com.javar.engine.GameConfig;
import com.javar.engine.GameSettings;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.engine.SoundId;
import com.javar.spells.SpellDefinition;
import com.javar.spells.SpellRegistry;

import java.awt.Color;

/**
 * Resolves target-locked auto-attacks, manual melee attacks, targeted/AoE/self spells,
 * cooldowns, hit flashes, and camera shake.
 */
public final class CombatSystem implements GameSystem {

    private static final double AUTO_ATTACK_RANGE = 96.0;
    private static final double MAX_TARGET_LOCK_RANGE = 620.0;

    private boolean subscribed = false;

    @Override
    public void update(World world, double dt) {
        if (!subscribed) {
            subscribed = true;
            world.events().subscribe(GameplayEvents.AttackRequestEvent.class, e -> handleMeleeAttack(world, e.attackerId()));
            world.events().subscribe(GameplayEvents.SkillRequestEvent.class, e -> handleClassSkill(world, e.casterId()));
            world.events().subscribe(GameplayEvents.CastSpellEvent.class, e -> handleCastSpell(world, e.casterId(), e.spellId()));
        }

        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING) {
            return;
        }

        session.actionBar.tickCooldowns(dt);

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

        processTargetLockedAutoAttack(world, session);
    }

    private void processTargetLockedAutoAttack(World world, SessionState session) {
        int playerId = session.playerEntityId;
        int targetId = session.lockedTargetId;
        if (!EntityId.isValid(targetId)) {
            return;
        }
        if (!world.isAlive(playerId) || !world.isAlive(targetId)) {
            session.lockedTargetId = EntityId.INVALID;
            return;
        }

        Stats targetStats = world.get(targetId, Stats.class);
        if (targetStats == null || targetStats.health <= 0) {
            session.lockedTargetId = EntityId.INVALID;
            return;
        }

        Transform pTr = world.get(playerId, Transform.class);
        Transform tTr = world.get(targetId, Transform.class);
        CombatState pCombat = world.get(playerId, CombatState.class);
        Stats pStats = world.get(playerId, Stats.class);
        if (pTr == null || tTr == null || pCombat == null || pStats == null) {
            return;
        }

        double dx = tTr.x - pTr.x;
        double dy = tTr.y - pTr.y;
        double dist = Math.hypot(dx, dy);

        if (dist > MAX_TARGET_LOCK_RANGE) {
            session.lockedTargetId = EntityId.INVALID;
            return;
        }

        if (dist <= AUTO_ATTACK_RANGE && pCombat.attackCooldown <= 0) {
            pTr.facing = dominantDirection(dx, dy);
            pCombat.attackCooldown = pStats.attackInterval;

            int slashEffectId = slashEffectFor(pTr.facing);
            EntitySpawners.spawnEffect(world, slashEffectId, tTr.x, tTr.y, 1, 0, 0);
            applyHit(world, playerId, targetId, pStats.effectiveAttack(), false);
            world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_HIT_MONSTER));
        }
    }

    private void handleCastSpell(World world, int casterId, String spellId) {
        if (!world.isAlive(casterId)) {
            return;
        }
        SpellDefinition spell = SpellRegistry.get(spellId);
        if (spell == null) {
            return;
        }
        SessionState session = world.requireResource(SessionState.class);
        Transform tr = world.get(casterId, Transform.class);
        Stats stats = world.get(casterId, Stats.class);
        if (tr == null || stats == null) {
            return;
        }

        double remCd = session.actionBar.remainingCooldown(spell.id());
        if (remCd > 0) {
            EntitySpawners.spawnFloatingText(world, String.format("CD %.1fs", remCd), new Color(210, 210, 215), tr.x + 8, tr.y - 12);
            return;
        }
        if (stats.mana < spell.manaCost()) {
            EntitySpawners.spawnFloatingText(world, "Not enough mana!", new Color(100, 165, 255), tr.x - 10, tr.y - 12);
            world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_BLOCKED));
            return;
        }

        switch (spell.targetMode()) {
            case SELF -> {
                stats.spendMana(spell.manaCost());
                session.actionBar.setCooldown(spell.id(), spell.cooldown());
                if (spell.healAmount() > 0) {
                    int healed = stats.heal(spell.healAmount());
                    EntitySpawners.spawnFloatingText(world, "+" + healed + " HP", new Color(80, 240, 120), tr.x + 12, tr.y - 10);
                }
                if (spell.appliesHaste()) {
                    EntitySpawners.addCondition(world, casterId, ConditionInstance.haste(45, 6.0));
                    EntitySpawners.spawnFloatingText(world, "HASTE!", new Color(195, 130, 255), tr.x + 12, tr.y - 18);
                }
                if (spell.effectId() >= 0) {
                    EntitySpawners.spawnEffect(world, spell.effectId(), tr.x, tr.y, 1, 0, 0);
                }
                world.events().emit(new GameplayEvents.SoundEvent(spell.soundId()));
            }
            case LOCKED_TARGET -> {
                int targetId = resolveSpellTarget(world, session, casterId, tr, spell.range());
                if (!EntityId.isValid(targetId)) {
                    EntitySpawners.spawnFloatingText(world, "No target in range!", new Color(255, 185, 90), tr.x - 16, tr.y - 12);
                    world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_BLOCKED));
                    return;
                }
                stats.spendMana(spell.manaCost());
                session.actionBar.setCooldown(spell.id(), spell.cooldown());

                Transform targetTr = world.require(targetId, Transform.class);
                tr.facing = dominantDirection(targetTr.x - tr.x, targetTr.y - tr.y);

                int power = spell.basePower() + (int) Math.round(stats.effectiveAttack() * spell.attackScaling());
                applyHit(world, casterId, targetId, power, true);
                if (spell.appliesBurn()) {
                    EntitySpawners.addCondition(world, targetId, ConditionInstance.fire(8, 1.5, 4.5));
                }
                if (spell.effectId() >= 0) {
                    EntitySpawners.spawnEffect(world, spell.effectId(), targetTr.x, targetTr.y, 1, 0, 0);
                }
                world.events().emit(new GameplayEvents.SoundEvent(spell.soundId()));
            }
            case AOE_SELF -> {
                stats.spendMana(spell.manaCost());
                session.actionBar.setCooldown(spell.id(), spell.cooldown());
                EntitySpawners.spawnFloatingText(world, spell.name() + "!", spell.badgeColor(), tr.x, tr.y - 18);
                if (spell.effectId() >= 0) {
                    EntitySpawners.spawnEffect(world, spell.effectId(), tr.x, tr.y, 1, 0, 0);
                }
                int power = spell.basePower() + (int) Math.round(stats.effectiveAttack() * spell.attackScaling());
                world.forEach(Stats.class, Transform.class, Identity.class, (targetId, targetStats, targetTr, targetIdComp) -> {
                    if (targetId == casterId || targetIdComp.faction != Faction.MONSTER) {
                        return;
                    }
                    if (Math.hypot(targetTr.x - tr.x, targetTr.y - tr.y) <= spell.range()) {
                        applyHit(world, casterId, targetId, power, true);
                        if (spell.appliesBurn()) {
                            EntitySpawners.addCondition(world, targetId, ConditionInstance.fire(8, 1.5, 4.5));
                        }
                        if (spell.effectId() >= 0) {
                            EntitySpawners.spawnEffect(world, spell.effectId(), targetTr.x, targetTr.y, 1, 0, 0);
                        }
                    }
                });
                world.events().emit(new GameplayEvents.SoundEvent(spell.soundId()));
            }
        }
    }

    private int resolveSpellTarget(World world, SessionState session, int casterId, Transform casterTr, double range) {
        int locked = session.lockedTargetId;
        if (EntityId.isValid(locked) && world.isAlive(locked)) {
            Transform tTr = world.get(locked, Transform.class);
            if (tTr != null && Math.hypot(tTr.x - casterTr.x, tTr.y - casterTr.y) <= range) {
                return locked;
            }
        }
        // Fallback: closest monster within range
        final int[] bestId = {EntityId.INVALID};
        final double[] bestDist = {range};
        world.forEach(Stats.class, Transform.class, Identity.class, (id, st, tr, identity) -> {
            if (id == casterId || identity.faction != Faction.MONSTER || st.health <= 0) {
                return;
            }
            double d = Math.hypot(tr.x - casterTr.x, tr.y - casterTr.y);
            if (d <= bestDist[0]) {
                bestDist[0] = d;
                bestId[0] = id;
            }
        });
        if (EntityId.isValid(bestId[0])) {
            session.lockedTargetId = bestId[0];
        }
        return bestId[0];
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

        int slashEffectId = slashEffectFor(tr.facing);
        double slashX = tr.x + tr.facing.dx() * (GameConfig.TILE_SIZE * 0.55);
        double slashY = tr.y + tr.facing.dy() * (GameConfig.TILE_SIZE * 0.55);
        if (atkIdentity.faction == Faction.PLAYER) {
            EntitySpawners.spawnEffect(world, slashEffectId, slashX, slashY, 1, 0, 0);
        }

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
            if (Collider.intersectsBox(targetTr.x, targetTr.y, targetCol, slashX, slashY, hitBoxW, hitBoxH)) {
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
        PlayerTag playerTag = world.get(casterId, PlayerTag.class);
        if (playerTag == null) {
            return;
        }
        String spellId = switch (playerTag.characterClass) {
            case WARRIOR -> "whirlwind";
            case ROGUE -> "energy_bolt";
            case SORCERER -> "inferno_nova";
        };
        handleCastSpell(world, casterId, spellId);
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
            targetCombat.invulnerableTimer = targetIdComp != null && targetIdComp.faction == Faction.PLAYER ? 0.55 : 0.12;
        }

        Color popupColor = (targetIdComp != null && targetIdComp.faction == Faction.PLAYER)
                ? new Color(255, 75, 75)
                : (critical ? new Color(255, 200, 60) : Color.WHITE);
        EntitySpawners.spawnFloatingText(world, "-" + dealt, popupColor, targetTr.x + 18, targetTr.y - 6);

        Camera camera = world.getResource(Camera.class);
        GameSettings settings = world.getResource(GameSettings.class);
        if (camera != null && (settings == null || settings.cameraShake)) {
            camera.addShake(0.14, critical ? 5.5 : 3.0);
        }
    }

    private static int slashEffectFor(Direction dir) {
        return switch (dir) {
            case UP -> 1;
            case RIGHT -> 2;
            case DOWN -> 3;
            case LEFT -> 4;
        };
    }

    private static Direction dominantDirection(double dx, double dy) {
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx >= 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return dy >= 0 ? Direction.DOWN : Direction.UP;
    }

    private static boolean areHostile(Faction a, Faction b) {
        return (a == Faction.PLAYER && b == Faction.MONSTER)
                || (a == Faction.MONSTER && b == Faction.PLAYER);
    }
}
