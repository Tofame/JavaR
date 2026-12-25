package com.javar.systems;

import com.javar.components.Collider;
import com.javar.components.CombatState;
import com.javar.components.ConditionInstance;
import com.javar.components.ConditionType;
import com.javar.components.Faction;
import com.javar.components.Identity;
import com.javar.components.Projectile;
import com.javar.components.SpellEffect;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.Camera;
import com.javar.engine.GameConfig;
import com.javar.engine.GameSettings;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.engine.SoundId;
import com.javar.world.TileMap;

import java.awt.Color;

/**
 * Updates flying arrows and magic bolts, resolves tile and entity collisions,
 * and triggers impact damage, elemental conditions, and procedural burst animations.
 */
public final class ProjectileSystem implements GameSystem {

    @Override
    public void update(World world, double dt) {
        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING) {
            return;
        }
        TileMap tileMap = world.getResource(TileMap.class);

        world.forEach(Projectile.class, Transform.class, (projId, proj, tr) -> {
            double stepX = proj.vx * dt;
            double stepY = proj.vy * dt;
            tr.x += stepX;
            tr.y += stepY;
            proj.traveled += Math.hypot(stepX, stepY);
            proj.spinAngle += dt * 22.0;

            if (proj.traveled >= proj.maxRange) {
                world.destroyEntity(projId);
                return;
            }

            if (tileMap != null) {
                int col = Math.floorDiv((int) Math.floor(tr.x), GameConfig.TILE_SIZE);
                int row = Math.floorDiv((int) Math.floor(tr.y), GameConfig.TILE_SIZE);
                if (tileMap.isSolid(col, row)) {
                    spawnImpactEffect(world, proj.kind, tr.x, tr.y);
                    world.destroyEntity(projId);
                    return;
                }
            }

            final boolean[] hitTarget = {false};
            world.forEach(Stats.class, Transform.class, Collider.class, (targetId, targetStats, targetTr, targetCol) -> {
                if (hitTarget[0] && !proj.piercing) {
                    return;
                }
                if (targetId == proj.ownerId || targetStats.health <= 0) {
                    return;
                }
                Identity id = world.get(targetId, Identity.class);
                if (id == null || !isHostile(proj.ownerFaction, id.faction)) {
                    return;
                }
                if (Collider.intersectsBox(targetTr.x, targetTr.y, targetCol, tr.x - 12, tr.y - 12, 24, 24)) {
                    applyProjectileHit(world, proj, targetId, targetStats, targetTr, id);
                    hitTarget[0] = true;
                }
            });

            if (hitTarget[0] && !proj.piercing) {
                world.destroyEntity(projId);
            }
        });
    }

    private void applyProjectileHit(
            World world,
            Projectile proj,
            int targetId,
            Stats targetStats,
            Transform targetTr,
            Identity targetIdComp
    ) {
        CombatState targetCombat = world.get(targetId, CombatState.class);
        if (targetCombat != null && targetCombat.invulnerableTimer > 0) {
            return;
        }

        int mitigated = Math.max(1, proj.damage - targetStats.effectiveDefense() / 2);
        int dealt = targetStats.applyDamage(mitigated);

        if (targetCombat != null) {
            targetCombat.hitFlashTimer = 0.16;
            targetCombat.invulnerableTimer = targetIdComp.faction == Faction.PLAYER ? 0.5 : 0.08;
        }

        if (proj.appliesBurn) {
            EntitySpawners.addCondition(world, targetId, ConditionInstance.fire(8, 1.5, 4.5));
        }
        if (proj.appliesSlow) {
            EntitySpawners.addCondition(world, targetId, new ConditionInstance(ConditionType.PARALYZE, 0, 40, -1, 3.5, -1));
        }
        if (proj.appliesBleed) {
            EntitySpawners.addCondition(world, targetId, new ConditionInstance(ConditionType.BLEEDING, 1, 7, 1.4, 4.5, -1));
        }

        Color popupColor = proj.critical ? new Color(255, 210, 65)
                : (proj.appliesBurn ? new Color(255, 130, 55) : (proj.appliesSlow ? new Color(115, 215, 255) : Color.WHITE));
        String label = proj.critical ? "-" + dealt + "!" : "-" + dealt;
        EntitySpawners.spawnFloatingText(world, label, popupColor, targetTr.x + 16, targetTr.y - 8);

        spawnImpactEffect(world, proj.kind, targetTr.x + GameConfig.TILE_SIZE * 0.5, targetTr.y + GameConfig.TILE_SIZE * 0.5);
        world.events().emit(new GameplayEvents.SoundEvent(
                proj.kind == Projectile.Kind.FIREBOLT || proj.kind == Projectile.Kind.FLAME_ARROW
                        ? SoundId.SFX_BURNING
                        : SoundId.SFX_HIT_MONSTER
        ));

        Camera camera = world.getResource(Camera.class);
        GameSettings settings = world.getResource(GameSettings.class);
        if (camera != null && (settings == null || settings.cameraShake)) {
            camera.addShake(0.11, proj.critical ? 4.5 : 2.2);
        }
    }

    private static void spawnImpactEffect(World world, Projectile.Kind kind, double x, double y) {
        switch (kind) {
            case FIREBOLT, FLAME_ARROW -> EntitySpawners.spawnSpellEffect(
                    world, SpellEffect.Kind.FIRE_BURST, x, y, 0.36, 48,
                    new Color(255, 120, 35), new Color(255, 225, 95), -1);
            case ENERGY_BOLT -> EntitySpawners.spawnSpellEffect(
                    world, SpellEffect.Kind.LIGHTNING_BURST, x, y, 0.32, 46,
                    new Color(95, 195, 255), new Color(220, 245, 255), -1);
            case FROST_ARROW -> EntitySpawners.spawnSpellEffect(
                    world, SpellEffect.Kind.FROST_BURST, x, y, 0.36, 44,
                    new Color(110, 220, 255), new Color(225, 250, 255), -1);
            case THROWING_DAGGER -> EntitySpawners.spawnSpellEffect(
                    world, SpellEffect.Kind.BLEED_BURST, x, y, 0.30, 34,
                    new Color(225, 45, 75), new Color(255, 165, 180), -1);
            case ARROW -> EntitySpawners.spawnSpellEffect(
                    world, SpellEffect.Kind.ARROW_SPARK, x, y, 0.22, 26,
                    new Color(245, 235, 190), Color.WHITE, -1);
        }
    }

    private static boolean isHostile(Faction a, Faction b) {
        return (a == Faction.PLAYER && b == Faction.MONSTER)
                || (a == Faction.MONSTER && b == Faction.PLAYER);
    }
}
