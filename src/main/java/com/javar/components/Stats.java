package com.javar.components;

/**
 * Combat and RPG progression statistics with separate base, equipment, and buff modifiers.
 */
public final class Stats {

    public int level = 1;
    public int xp = 0;
    public int xpToNextLevel = 100;

    public int baseMaxHealth;
    public int baseMaxMana;
    public int baseAttack;
    public int baseDefense;

    public int equipMaxHealth;
    public int equipMaxMana;
    public int equipAttack;
    public int equipDefense;
    public int equipCritChance;
    public int equipSpeedBonusPct;

    public int buffMaxHealth;
    public int buffMaxMana;

    public int health;
    public int mana;
    public double attackInterval;

    public Stats(int maxHealth, int maxMana, int baseAttack, int baseDefense, double attackInterval) {
        this.baseMaxHealth = maxHealth;
        this.baseMaxMana = maxMana;
        this.baseAttack = baseAttack;
        this.baseDefense = baseDefense;
        this.health = maxHealth;
        this.mana = maxMana;
        this.attackInterval = attackInterval;
    }

    public int effectiveMaxHealth() {
        return Math.max(1, baseMaxHealth + equipMaxHealth + buffMaxHealth);
    }

    public int effectiveMaxMana() {
        return Math.max(0, baseMaxMana + equipMaxMana + buffMaxMana);
    }

    public int effectiveAttack() {
        return Math.max(1, baseAttack + equipAttack);
    }

    public int effectiveDefense() {
        return Math.max(0, baseDefense + equipDefense);
    }

    public int effectiveCritChance() {
        return Math.max(0, Math.min(85, 5 + equipCritChance));
    }

    public double equipSpeedMultiplier() {
        return 1.0 + Math.max(0, equipSpeedBonusPct) / 100.0;
    }

    public double healthRatio() {
        return Math.max(0.0, Math.min(1.0, (double) health / effectiveMaxHealth()));
    }

    public double manaRatio() {
        int max = effectiveMaxMana();
        return max <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, (double) mana / max));
    }

    public int applyDamage(int rawAmount) {
        int dmg = Math.max(1, rawAmount);
        health = Math.max(0, health - dmg);
        return dmg;
    }

    public int heal(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int before = health;
        health = Math.min(effectiveMaxHealth(), health + amount);
        return health - before;
    }

    public int restoreMana(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int before = mana;
        mana = Math.min(effectiveMaxMana(), mana + amount);
        return mana - before;
    }

    public boolean spendMana(int cost) {
        if (mana < cost) {
            return false;
        }
        mana -= cost;
        return true;
    }

    public void clampVitals() {
        health = Math.max(0, Math.min(health, effectiveMaxHealth()));
        mana = Math.max(0, Math.min(mana, effectiveMaxMana()));
    }

    public boolean addXp(int amount) {
        xp += Math.max(0, amount);
        boolean leveledUp = false;
        while (xp >= xpToNextLevel) {
            xp -= xpToNextLevel;
            level++;
            xpToNextLevel = Math.round(xpToNextLevel * 1.45f);
            baseMaxHealth += 20;
            baseMaxMana += 15;
            baseAttack += 3;
            baseDefense += 2;
            health = effectiveMaxHealth();
            mana = effectiveMaxMana();
            leveledUp = true;
        }
        return leveledUp;
    }
}
