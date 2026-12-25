package com.javar.components;

/**
 * Per-entity active status effect instance (never shared across entities).
 */
public final class ConditionInstance {

    public final ConditionType type;
    public final int subId;
    public final int value;
    public final double tickInterval; // <= 0 for stat/state modifiers
    public final int effectId;        // -1 for none
    public final boolean infinite;

    public double remainingDuration;
    public double tickAccumulator;
    public boolean applied;

    public ConditionInstance(
            ConditionType type,
            int subId,
            int value,
            double tickInterval,
            double duration,
            int effectId
    ) {
        this.type = type;
        this.subId = subId;
        this.value = value;
        this.tickInterval = tickInterval;
        this.remainingDuration = duration;
        this.infinite = duration < 0;
        this.effectId = effectId;
        this.tickAccumulator = tickInterval; // tick immediately upon application for DoT/HoT
        this.applied = false;
    }

    public boolean isPeriodic() {
        return tickInterval > 0;
    }

    public static ConditionInstance fire(int damagePerTick, double tickInterval, double duration) {
        return new ConditionInstance(ConditionType.FIRE, 0, damagePerTick, tickInterval, duration, 0);
    }

    public static ConditionInstance poison(int damagePerTick, double tickInterval, double duration) {
        return new ConditionInstance(ConditionType.POISON, 0, damagePerTick, tickInterval, duration, -1);
    }

    public static ConditionInstance regenHealth(int healPerTick, double tickInterval, double duration) {
        return new ConditionInstance(ConditionType.REGEN_HEALTH, 0, healPerTick, tickInterval, duration, -1);
    }

    public static ConditionInstance increaseMaxHealth(int bonusHp, double duration) {
        return new ConditionInstance(ConditionType.INCREASE_MAX_HEALTH, 0, bonusHp, -1, duration, -1);
    }

    public static ConditionInstance haste(int percentSpeedBoost, double duration) {
        return new ConditionInstance(ConditionType.HASTE, 0, percentSpeedBoost, -1, duration, -1);
    }
}
