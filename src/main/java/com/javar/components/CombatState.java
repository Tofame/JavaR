package com.javar.components;

/**
 * Runtime combat timers (attack cooldown, invulnerability window, hit flash, skill cooldown).
 */
public final class CombatState {

    public double attackCooldown = 0.0;
    public double skillCooldown = 0.0;
    public double invulnerableTimer = 0.0;
    public double hitFlashTimer = 0.0;
    public int attackRange = 54;
    public int xpReward = 35;
    public int goldReward = 15;
}
