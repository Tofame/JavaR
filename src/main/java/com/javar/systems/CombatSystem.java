package com.javar.systems;

import com.javar.appearance.Direction;
import com.javar.components.Collider;
import com.javar.components.CombatState;
import com.javar.components.ConditionInstance;
import com.javar.components.ConditionType;
import com.javar.components.Equipment;
import com.javar.components.Faction;
import com.javar.components.Identity;
import com.javar.components.MonsterMeta;
import com.javar.components.PlayerTag;
import com.javar.components.Projectile;
import com.javar.components.SpellEffect;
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
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemDefinition;
import com.javar.items.ItemInstance;
import com.javar.spells.SpellDefinition;
import com.javar.spells.SpellRegistry;

import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Resolves melee and ranged bow/staff target-locked auto-attacks, animated projectile spells,
 * procedural AoE/self spell animations, critical strikes, and cooldowns.
 */
public final class CombatSystem implements GameSystem {

    private static final double MELEE_AUTO_ATTACK_RANGE = 96.0;
    private static final double MAX_TARGET_LOCK_RANGE = 620.0;
    private static final double ARROW_SPEED = 560.0;
    private static final double BOLT_SPEED = 520.0;

    private boolean subscribed = false;

    @Override
    public void update(World world, double dt) {
        if (!subscribed) {
            subscribed = true;
            world.events().subscribe(GameplayEvents.AttackRequestEvent.class, e -> handleManualAttack(world, e.attackerId()));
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
        processBossSpecials(world, session, dt);
    }

    private void processBossSpecials(World world, SessionState session, double dt) {
        int playerId = session.playerEntityId;
        if (!world.isAlive(playerId)) {
            return;
        }
        Transform pTr = world.get(playerId, Transform.class);
        if (pTr == null) {
            return;
        }

        world.forEach(MonsterMeta.class, Transform.class, Stats.class, (bossId, meta, bTr, bStats) -> {
            if (!meta.isBoss || bStats.health <= 0) {
                return;
            }
            double dist = Math.hypot(pTr.x - bTr.x, pTr.y - bTr.y);
            if (dist > 340.0) {
                return;
            }
            meta.bossSpecialCooldown -= dt;
            if (meta.bossSpecialCooldown <= 0) {
                meta.bossSpecialCooldown = 6.0;
                EntitySpawners.addCondition(world, bossId, ConditionInstance.haste(35, 3.5));
                EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.INFERNO_NOVA,
                        bTr.x + GameConfig.TILE_SIZE * 0.5, bTr.y + GameConfig.TILE_SIZE * 0.5,
                        0.55, 130, new Color(210, 30, 45), new Color(255, 125, 125), -1);
                EntitySpawners.spawnFloatingText(world, "BLOODMOON HOWL!", new Color(255, 65, 80), bTr.x - 16, bTr.y - 24);
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_BURNING));
                if (dist <= 130.0) {
                    applyHit(world, bossId, playerId, (int) Math.round(bStats.effectiveAttack() * 1.25), true);
                    EntitySpawners.addCondition(world, playerId, new ConditionInstance(ConditionType.BLEEDING, 2, 7, 1.5, 4.5, -1));
                }
            }
        });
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
        Equipment pEquip = world.get(playerId, Equipment.class);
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

        ItemDefinition rhWeapon = getRightHandWeapon(pEquip);
        boolean ranged = rhWeapon != null && rhWeapon.isRangedWeapon();
        double reach = ranged ? rhWeapon.attackRange() : MELEE_AUTO_ATTACK_RANGE;

        if (dist <= reach && pCombat.attackCooldown <= 0) {
            pTr.facing = dominantDirection(dx, dy);
            pCombat.attackCooldown = ranged ? Math.max(0.45, pStats.attackInterval + 0.12) : pStats.attackInterval;

            if (ranged) {
                fireRangedAutoAttack(world, playerId, pTr, tTr, pStats, pEquip, rhWeapon);
            } else {
                boolean crit = rollCrit(pStats);
                int dmg = crit ? (int) Math.round(pStats.effectiveAttack() * 1.55) : pStats.effectiveAttack();
                EntitySpawners.spawnEffect(world, slashEffectFor(pTr.facing), tTr.x, tTr.y, 1, 0, 0);
                applyHit(world, playerId, targetId, dmg, crit);
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_HIT_MONSTER));
            }
        }
    }

    private void fireRangedAutoAttack(
            World world,
            int playerId,
            Transform pTr,
            Transform tTr,
            Stats pStats,
            Equipment pEquip,
            ItemDefinition weapon
    ) {
        boolean burn = weapon.appliesBurnOnHit();
        boolean slow = weapon.appliesSlowOnHit();
        Projectile.Kind kind = weapon.requiresAmmo() ? Projectile.Kind.ARROW : Projectile.Kind.FIREBOLT;

        if (weapon.requiresAmmo()) {
            ItemInstance ammo = pEquip != null ? pEquip.get(EquipmentSlot.AMMO) : null;
            if (ammo == null || ammo.quantity() <= 0) {
                EntitySpawners.spawnFloatingText(world, "Out of Arrows!", new Color(255, 160, 75), pTr.x, pTr.y - 14);
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_BLOCKED));
                return;
            }
            if (ammo.definition().appliesBurnOnHit()) {
                kind = Projectile.Kind.FLAME_ARROW;
                burn = true;
            } else if (ammo.definition().appliesSlowOnHit()) {
                kind = Projectile.Kind.FROST_ARROW;
                slow = true;
            }
            ammo.addQuantity(-1);
            if (ammo.quantity() <= 0 && pEquip != null) {
                pEquip.unequip(EquipmentSlot.AMMO);
                EntitySpawners.syncEquipment(world, playerId);
            }
        }

        double startX = pTr.x + GameConfig.TILE_SIZE * 0.5;
        double startY = pTr.y + GameConfig.TILE_SIZE * 0.5;
        double targetX = tTr.x + GameConfig.TILE_SIZE * 0.5;
        double targetY = tTr.y + GameConfig.TILE_SIZE * 0.5;
        double angle = Math.atan2(targetY - startY, targetX - startX);

        boolean crit = rollCrit(pStats);
        int dmg = crit ? (int) Math.round(pStats.effectiveAttack() * 1.6) : pStats.effectiveAttack();
        double speed = weapon.requiresAmmo() ? ARROW_SPEED : BOLT_SPEED;

        EntitySpawners.spawnProjectile(
                world, kind, playerId, Faction.PLAYER,
                startX, startY, Math.cos(angle) * speed, Math.sin(angle) * speed,
                weapon.attackRange() + 40, dmg, crit, burn, slow, false
        );
        world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_PARRY));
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

        double centerX = tr.x + GameConfig.TILE_SIZE * 0.5;
        double centerY = tr.y + GameConfig.TILE_SIZE * 0.5;

        switch (spell.targetMode()) {
            case SELF -> {
                stats.spendMana(spell.manaCost());
                session.actionBar.setCooldown(spell.id(), spell.cooldown());
                if (spell.healAmount() > 0) {
                    int healed = stats.heal(spell.healAmount());
                    EntitySpawners.spawnFloatingText(world, "+" + healed + " HP", new Color(80, 240, 120), tr.x + 12, tr.y - 10);
                    EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.HEAL_AURA, centerX, centerY, 0.75, 58,
                            new Color(70, 240, 130), new Color(255, 240, 140), casterId);
                }
                if (spell.appliesHaste()) {
                    EntitySpawners.addCondition(world, casterId, ConditionInstance.haste(45, 6.0));
                    EntitySpawners.spawnFloatingText(world, "HASTE!", new Color(195, 130, 255), tr.x + 12, tr.y - 18);
                    EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.HASTE_WIND, centerX, centerY, 0.85, 52,
                            new Color(185, 125, 255), new Color(110, 225, 255), casterId);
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
                double tx = targetTr.x + GameConfig.TILE_SIZE * 0.5;
                double ty = targetTr.y + GameConfig.TILE_SIZE * 0.5;
                double baseAngle = Math.atan2(ty - centerY, tx - centerX);
                tr.facing = dominantDirection(tx - centerX, ty - centerY);

                int power = spell.basePower() + (int) Math.round(stats.effectiveAttack() * spell.attackScaling());

                switch (spell.id()) {
                    case "arrow_volley" -> {
                        double spreadStep = Math.toRadians(11.0);
                        for (int i = -2; i <= 2; i++) {
                            double ang = baseAngle + i * spreadStep;
                            EntitySpawners.spawnProjectile(
                                    world, Projectile.Kind.ARROW, casterId, Faction.PLAYER,
                                    centerX, centerY, Math.cos(ang) * ARROW_SPEED, Math.sin(ang) * ARROW_SPEED,
                                    spell.range() + 40, power, i == 0, false, false, false
                            );
                        }
                        EntitySpawners.spawnFloatingText(world, "Arrow Volley!", spell.badgeColor(), tr.x, tr.y - 18);
                    }
                    case "fan_of_knives" -> {
                        double spreadStep = Math.toRadians(14.0);
                        for (int i = -3; i <= 3; i++) {
                            double ang = baseAngle + i * spreadStep;
                            int pid = world.createEntity();
                            world.add(pid, new Transform(centerX, centerY, Direction.DOWN));
                            world.add(pid, new Projectile(
                                    Projectile.Kind.THROWING_DAGGER, casterId, Faction.PLAYER,
                                    Math.cos(ang) * 510.0, Math.sin(ang) * 510.0,
                                    spell.range(), power, i == 0, false, false, true, false
                            ));
                        }
                        EntitySpawners.spawnFloatingText(world, "Fan of Knives!", spell.badgeColor(), tr.x, tr.y - 18);
                    }
                    case "shadow_step" -> {
                        // Leave smoky shadow clone at origin, blink next to target, execute critical X-slash!
                        EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.SHADOW_CLONE, centerX, centerY, 0.55, 42,
                                new Color(150, 65, 235), new Color(60, 25, 110), -1);
                        double behindX = targetTr.x - Math.cos(baseAngle) * 42.0;
                        double behindY = targetTr.y - Math.sin(baseAngle) * 42.0;
                        com.javar.world.TileMap map = world.getResource(com.javar.world.TileMap.class);
                        if (map == null || !map.isSolid(
                                Math.floorDiv((int) Math.floor(behindX + 32), GameConfig.TILE_SIZE),
                                Math.floorDiv((int) Math.floor(behindY + 32), GameConfig.TILE_SIZE))) {
                            tr.x = behindX;
                            tr.y = behindY;
                        }
                        tr.facing = dominantDirection(targetTr.x - tr.x, targetTr.y - tr.y);
                        applyHit(world, casterId, targetId, power, true);
                        EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.SHADOW_CROSS, tx, ty, 0.42, 54,
                                new Color(220, 55, 130), new Color(195, 110, 255), -1);
                        EntitySpawners.spawnFloatingText(world, "SHADOW STEP!", spell.badgeColor(), tr.x, tr.y - 20);
                    }
                    case "chain_lightning" -> castChainLightning(world, casterId, centerX, centerY, targetId, power);
                    case "meteor_storm" -> castMeteorStorm(world, casterId, tx, ty, power);
                    default -> {
                        Projectile.Kind projKind = "power_shot".equals(spell.id())
                                ? Projectile.Kind.FLAME_ARROW
                                : Projectile.Kind.FIREBOLT;
                        boolean piercing = "power_shot".equals(spell.id());
                        double speed = piercing ? ARROW_SPEED * 1.25 : BOLT_SPEED;
                        EntitySpawners.spawnProjectile(
                                world, projKind, casterId, Faction.PLAYER,
                                centerX, centerY, Math.cos(baseAngle) * speed, Math.sin(baseAngle) * speed,
                                spell.range() + 60, power, true, spell.appliesBurn(), false, piercing
                        );
                    }
                }
                world.events().emit(new GameplayEvents.SoundEvent(spell.soundId()));
            }
            case AOE_SELF -> {
                stats.spendMana(spell.manaCost());
                session.actionBar.setCooldown(spell.id(), spell.cooldown());
                EntitySpawners.spawnFloatingText(world, spell.name() + "!", spell.badgeColor(), tr.x, tr.y - 18);

                boolean isShatter = "earthshatter".equals(spell.id());
                if (isShatter) {
                    EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.EARTHSHATTER, centerX, centerY, 0.60, spell.range(),
                            new Color(235, 155, 55), new Color(255, 230, 140), -1);
                } else {
                    EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.WHIRLWIND_SLASH, centerX, centerY, 0.48, spell.range(),
                            new Color(245, 205, 85), Color.WHITE, casterId);
                }

                int power = spell.basePower() + (int) Math.round(stats.effectiveAttack() * spell.attackScaling());
                world.forEach(Stats.class, Transform.class, Identity.class, (targetId, targetStats, targetTr, targetIdComp) -> {
                    if (targetId == casterId || targetIdComp.faction != Faction.MONSTER || targetStats.health <= 0) {
                        return;
                    }
                    if (Math.hypot(targetTr.x - tr.x, targetTr.y - tr.y) <= spell.range()) {
                        applyHit(world, casterId, targetId, power, true);
                        if (isShatter) {
                            EntitySpawners.addCondition(world, targetId, new ConditionInstance(ConditionType.STUN, 0, 1, -1, 1.5, -1));
                            EntitySpawners.spawnFloatingText(world, "STUNNED!", new Color(255, 220, 90), targetTr.x + 6, targetTr.y - 22);
                        }
                        if (spell.appliesBurn()) {
                            EntitySpawners.addCondition(world, targetId, ConditionInstance.fire(8, 1.5, 4.5));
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

    private void handleManualAttack(World world, int attackerId) {
        if (!world.isAlive(attackerId)) {
            return;
        }
        Transform tr = world.get(attackerId, Transform.class);
        Stats atkStats = world.get(attackerId, Stats.class);
        CombatState combat = world.get(attackerId, CombatState.class);
        Identity atkIdentity = world.get(attackerId, Identity.class);
        if (tr == null || atkStats == null || combat == null || atkIdentity == null || combat.attackCooldown > 0) {
            return;
        }

        // If player has a ranged weapon equipped, fire a shot forward!
        if (atkIdentity.faction == Faction.PLAYER) {
            Equipment equip = world.get(attackerId, Equipment.class);
            ItemDefinition rh = getRightHandWeapon(equip);
            if (rh != null && rh.isRangedWeapon()) {
                combat.attackCooldown = Math.max(0.45, atkStats.attackInterval + 0.12);
                Transform fakeTarget = new Transform(tr.x + tr.facing.dx() * 200, tr.y + tr.facing.dy() * 200, tr.facing);
                fireRangedAutoAttack(world, attackerId, tr, fakeTarget, atkStats, equip, rh);
                return;
            }
        }

        // Enemy ranged archers (e.g. Bandit Archer) fire arrows at the player!
        if (atkIdentity.faction == Faction.MONSTER) {
            MonsterMeta meta = world.get(attackerId, MonsterMeta.class);
            if (meta != null && meta.rangedArcher) {
                SessionState session = world.requireResource(SessionState.class);
                Transform pTr = world.isAlive(session.playerEntityId)
                        ? world.get(session.playerEntityId, Transform.class)
                        : null;
                if (pTr != null) {
                    combat.attackCooldown = atkStats.attackInterval;
                    double sx = tr.x + GameConfig.TILE_SIZE * 0.5;
                    double sy = tr.y + GameConfig.TILE_SIZE * 0.5;
                    double ang = Math.atan2((pTr.y + 32) - sy, (pTr.x + 32) - sx);
                    EntitySpawners.spawnProjectile(
                            world, Projectile.Kind.ARROW, attackerId, Faction.MONSTER,
                            sx, sy, Math.cos(ang) * 430.0, Math.sin(ang) * 430.0,
                            320.0, atkStats.effectiveAttack(), false, false, false, false
                    );
                    world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_PARRY));
                    return;
                }
            }
        }

        combat.attackCooldown = atkStats.attackInterval;

        double slashX = tr.x + tr.facing.dx() * (GameConfig.TILE_SIZE * 0.55);
        double slashY = tr.y + tr.facing.dy() * (GameConfig.TILE_SIZE * 0.55);
        if (atkIdentity.faction == Faction.PLAYER) {
            EntitySpawners.spawnEffect(world, slashEffectFor(tr.facing), slashX, slashY, 1, 0, 0);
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

    private void castChainLightning(World world, int casterId, double startX, double startY, int firstTargetId, int basePower) {
        java.util.List<Integer> hitIds = new java.util.ArrayList<>();
        java.util.List<Double> ptsX = new java.util.ArrayList<>();
        java.util.List<Double> ptsY = new java.util.ArrayList<>();
        ptsX.add(startX);
        ptsY.add(startY);

        int currentId = firstTargetId;
        int power = basePower;
        for (int hop = 0; hop < 4 && EntityId.isValid(currentId); hop++) {
            Transform tTr = world.get(currentId, Transform.class);
            if (tTr == null) {
                break;
            }
            double cx = tTr.x + GameConfig.TILE_SIZE * 0.5;
            double cy = tTr.y + GameConfig.TILE_SIZE * 0.5;
            hitIds.add(currentId);
            ptsX.add(cx);
            ptsY.add(cy);

            applyHit(world, casterId, currentId, power, hop == 0);
            EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.LIGHTNING_BURST, cx, cy, 0.34, 44,
                    new Color(90, 200, 255), Color.WHITE, -1);

            power = Math.max(8, (int) Math.round(power * 0.82));
            // Find next nearest unhit monster within 220 px
            final int[] nextId = {EntityId.INVALID};
            final double[] bestD = {220.0};
            world.forEach(Stats.class, Transform.class, Identity.class, (id, st, tr, ident) -> {
                if (id == casterId || ident.faction != Faction.MONSTER || st.health <= 0 || hitIds.contains(id)) {
                    return;
                }
                double d = Math.hypot((tr.x + 32) - cx, (tr.y + 32) - cy);
                if (d < bestD[0]) {
                    bestD[0] = d;
                    nextId[0] = id;
                }
            });
            currentId = nextId[0];
        }

        int fxId = EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.CHAIN_LIGHTNING, startX, startY, 0.38, 1.0,
                new Color(85, 195, 255), Color.WHITE, -1);
        SpellEffect fx = world.require(fxId, SpellEffect.class);
        fx.chainX = ptsX.stream().mapToDouble(Double::doubleValue).toArray();
        fx.chainY = ptsY.stream().mapToDouble(Double::doubleValue).toArray();
    }

    private void castMeteorStorm(World world, int casterId, double centerX, double centerY, int power) {
        double[][] offsets = {{0, 0}, {-52, 28}, {54, -24}};
        for (double[] off : offsets) {
            double mx = centerX + off[0];
            double my = centerY + off[1];
            EntitySpawners.spawnSpellEffect(world, SpellEffect.Kind.METEOR_STRIKE, mx, my, 0.65, 86,
                    new Color(255, 85, 30), new Color(255, 225, 105), -1);
        }
        world.forEach(Stats.class, Transform.class, Identity.class, (targetId, st, tr, ident) -> {
            if (targetId == casterId || ident.faction != Faction.MONSTER || st.health <= 0) {
                return;
            }
            double dist = Math.hypot((tr.x + 32) - centerX, (tr.y + 32) - centerY);
            if (dist <= 135.0) {
                applyHit(world, casterId, targetId, power, true);
                EntitySpawners.addCondition(world, targetId, ConditionInstance.fire(9, 1.4, 4.5));
            }
        });
    }

    private void handleClassSkill(World world, int casterId) {
        PlayerTag playerTag = world.get(casterId, PlayerTag.class);
        if (playerTag == null) {
            return;
        }
        String spellId = switch (playerTag.characterClass) {
            case WARRIOR -> "whirlwind";
            case ROGUE -> "shadow_step";
            case SORCERER -> "chain_lightning";
            case BOWMAN -> "arrow_volley";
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

        // Apply monster on-hit elemental/bleed conditions (Venom Slime Poison, Magma Slime Fire, Wolf/Boss Bleed)
        MonsterMeta atkMeta = world.get(attackerId, MonsterMeta.class);
        if (atkMeta != null && atkMeta.onHitCondition != null) {
            switch (atkMeta.onHitCondition) {
                case POISON -> EntitySpawners.addCondition(world, targetId, ConditionInstance.poison(6, 1.8, 5.5));
                case FIRE -> EntitySpawners.addCondition(world, targetId, ConditionInstance.fire(7, 1.6, 5.0));
                case BLEEDING -> EntitySpawners.addCondition(world, targetId, new ConditionInstance(ConditionType.BLEEDING, 1, 6, 1.5, 4.5, -1));
                default -> {
                }
            }
        }

        Color popupColor = (targetIdComp != null && targetIdComp.faction == Faction.PLAYER)
                ? new Color(255, 75, 75)
                : (critical ? new Color(255, 200, 60) : Color.WHITE);
        EntitySpawners.spawnFloatingText(world, critical ? "-" + dealt + "!" : "-" + dealt, popupColor, targetTr.x + 18, targetTr.y - 6);

        Camera camera = world.getResource(Camera.class);
        GameSettings settings = world.getResource(GameSettings.class);
        if (camera != null && (settings == null || settings.cameraShake)) {
            camera.addShake(0.14, critical ? 5.5 : 3.0);
        }
    }

    private static ItemDefinition getRightHandWeapon(Equipment equip) {
        if (equip == null) {
            return null;
        }
        ItemInstance rh = equip.get(EquipmentSlot.RIGHT_HAND);
        return rh == null ? null : rh.definition();
    }

    private static boolean rollCrit(Stats stats) {
        return ThreadLocalRandom.current().nextInt(100) < stats.effectiveCritChance();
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
