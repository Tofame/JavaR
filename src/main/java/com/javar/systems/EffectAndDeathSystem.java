package com.javar.systems;

import com.javar.components.CombatState;
import com.javar.components.Faction;
import com.javar.components.FloatingText;
import com.javar.components.Identity;
import com.javar.components.Inventory;
import com.javar.components.MonsterMeta;
import com.javar.components.SpellEffect;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.VisualEffect;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.engine.SoundId;
import com.javar.items.ItemInstance;
import com.javar.items.ItemRegistry;

import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Advances ephemeral effects/floating texts and handles entity death, XP/loot rewards, and game over.
 */
public final class EffectAndDeathSystem implements GameSystem {

    @Override
    public void update(World world, double dt) {
        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING) {
            return;
        }

        // 1. Advance visual effects & procedural spell effects
        world.forEach(VisualEffect.class, (id, fx) -> {
            fx.elapsed += dt;
            if (fx.elapsed >= fx.duration) {
                world.destroyEntity(id);
            }
        });

        world.forEach(SpellEffect.class, Transform.class, (id, fx, tr) -> {
            fx.elapsed += dt;
            if (fx.followEntityId >= 0 && world.isAlive(fx.followEntityId)) {
                Transform follow = world.get(fx.followEntityId, Transform.class);
                if (follow != null) {
                    tr.x = follow.x + com.javar.engine.GameConfig.TILE_SIZE * 0.5;
                    tr.y = follow.y + com.javar.engine.GameConfig.TILE_SIZE * 0.5;
                }
            }
            if (fx.elapsed >= fx.duration) {
                world.destroyEntity(id);
            }
        });

        // 2. Advance floating combat texts
        world.forEach(FloatingText.class, Transform.class, (id, ft, tr) -> {
            ft.elapsed += dt;
            tr.y -= ft.riseSpeed * dt;
            if (ft.elapsed >= ft.duration) {
                world.destroyEntity(id);
            }
        });

        // 3. Death handling
        world.forEach(Stats.class, Identity.class, (id, stats, identity) -> {
            if (stats.health > 0) {
                return;
            }
            Transform tr = world.get(id, Transform.class);
            if (identity.faction == Faction.PLAYER) {
                session.state = GameState.GAME_OVER;
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_GAME_OVER));
                return;
            }
            if (identity.faction == Faction.MONSTER) {
                rewardPlayerForKill(world, session, id, tr);
                if (tr != null) {
                    EntitySpawners.spawnEffect(world, 5, tr.x, tr.y, 1, 0, 0);
                }
                world.destroyEntity(id);
            }
        });
    }

    private void rewardPlayerForKill(World world, SessionState session, int monsterId, Transform monsterTr) {
        int playerId = session.playerEntityId;
        if (!world.isAlive(playerId)) {
            return;
        }
        CombatState mCombat = world.get(monsterId, CombatState.class);
        int xpGain = mCombat != null ? mCombat.xpReward : 35;
        int goldGain = mCombat != null ? mCombat.goldReward : 15;

        Stats pStats = world.get(playerId, Stats.class);
        Inventory pInv = world.get(playerId, Inventory.class);
        Transform pTr = world.get(playerId, Transform.class);

        if (pInv != null) {
            pInv.gold += goldGain;
            MonsterMeta meta = world.get(monsterId, MonsterMeta.class);
            if (meta != null && meta.guaranteedLootId != null && monsterTr != null) {
                EntitySpawners.spawnGroundItem(world, new ItemInstance(ItemRegistry.get(meta.guaranteedLootId), 1), monsterTr.x + 8, monsterTr.y + 8);
                EntitySpawners.spawnGroundItem(world, new ItemInstance(ItemRegistry.get("flaming_arrows"), 30), monsterTr.x + 36, monsterTr.y + 18);
                EntitySpawners.spawnFloatingText(world, "BOSS SLAIN!", new Color(255, 210, 65), monsterTr.x - 16, monsterTr.y - 26);
                world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_FANFARE));
            } else {
                double roll = ThreadLocalRandom.current().nextDouble();
                ItemInstance drop = null;
                if (roll < 0.30) {
                    drop = new ItemInstance(ItemRegistry.get("steel_arrows"), 15);
                } else if (roll < 0.55) {
                    drop = new ItemInstance(ItemRegistry.get("health_potion"), 1);
                } else if (roll < 0.72) {
                    drop = new ItemInstance(ItemRegistry.get("flaming_arrows"), 10);
                } else if (roll < 0.85) {
                    drop = new ItemInstance(ItemRegistry.get("hunters_ring"), 1);
                }
                if (drop != null && monsterTr != null) {
                    EntitySpawners.spawnGroundItem(world, drop, monsterTr.x + 12, monsterTr.y + 12);
                }
            }
        }

        if (monsterTr != null) {
            EntitySpawners.spawnFloatingText(world, "+" + xpGain + " XP  +" + goldGain + "g", new Color(255, 225, 95), monsterTr.x, monsterTr.y);
        }

        if (pStats != null && pStats.addXp(xpGain)) {
            if (pTr != null) {
                EntitySpawners.spawnEffect(world, 5, pTr.x, pTr.y, 1, 0, 0);
                EntitySpawners.spawnFloatingText(world, "LEVEL UP! LV." + pStats.level, new Color(255, 240, 110), pTr.x - 16, pTr.y - 24);
            }
            world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_LEVEL_UP));
        } else {
            world.events().emit(new GameplayEvents.SoundEvent(SoundId.SFX_COIN));
        }
    }
}
