package com.javar.components;

/**
 * Monster-specific combat, boss, and visual traits.
 */
public final class MonsterMeta {

    public final String templateId;
    public final boolean isBoss;
    public final boolean rangedArcher;
    public final ConditionType onHitCondition; // nullable
    public final boolean bounceAnimation;
    public final String guaranteedLootId;      // nullable
    public double bossSpecialCooldown = 4.0;

    public MonsterMeta(
            String templateId,
            boolean isBoss,
            boolean rangedArcher,
            ConditionType onHitCondition,
            boolean bounceAnimation,
            String guaranteedLootId
    ) {
        this.templateId = templateId;
        this.isBoss = isBoss;
        this.rangedArcher = rangedArcher;
        this.onHitCondition = onHitCondition;
        this.bounceAnimation = bounceAnimation;
        this.guaranteedLootId = guaranteedLootId;
    }
}
