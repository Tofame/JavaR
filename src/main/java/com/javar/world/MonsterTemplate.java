package com.javar.world;

import com.javar.components.ConditionType;

import java.awt.Color;

/**
 * Immutable monster archetype blueprint used by {@link MonsterFactory} and {@link com.javar.systems.SpawnSystem}.
 */
public record MonsterTemplate(
        String id,
        String name,
        String spriteKey,
        Color tintColor,
        double renderScale,
        int maxHp,
        int attack,
        int defense,
        double speed,
        double attackInterval,
        int attackRange,
        double aggroRange,
        double leashRange,
        int xpReward,
        int goldReward,
        boolean isBoss,
        boolean rangedArcher,
        ConditionType onHitCondition,
        boolean bounceAnimation,
        String guaranteedLootId
) {
}
