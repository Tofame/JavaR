package com.javar.components;

/**
 * Playable RPG classes with distinct base stats, signature skills, and starting equipment.
 */
public enum CharacterClass {
    WARRIOR(
            "Warrior",
            "Frontline bruiser with heavy armor & Whirlwind.",
            210, 80, 14, 7, 235.0,
            "Whirlwind", 25, 3.0
    ),
    ROGUE(
            "Rogue",
            "Agile dual-wielder with high crit & burst.",
            150, 110, 16, 3, 280.0,
            "Energy Bolt", 16, 1.3
    ),
    SORCERER(
            "Sorcerer",
            "High mana spellcaster with Flame Strike & Nova.",
            130, 220, 11, 2, 245.0,
            "Inferno Nova", 40, 4.8
    ),
    BOWMAN(
            "Bowman",
            "Ranged marksman firing arrows & Arrow Volley.",
            155, 130, 13, 4, 265.0,
            "Arrow Volley", 26, 3.2
    );

    public final String displayName;
    public final String description;
    public final int baseHp;
    public final int baseMana;
    public final int baseAttack;
    public final int baseDefense;
    public final double baseSpeed;
    public final String skillName;
    public final int skillManaCost;
    public final double skillCooldown;

    CharacterClass(
            String displayName,
            String description,
            int baseHp,
            int baseMana,
            int baseAttack,
            int baseDefense,
            double baseSpeed,
            String skillName,
            int skillManaCost,
            double skillCooldown
    ) {
        this.displayName = displayName;
        this.description = description;
        this.baseHp = baseHp;
        this.baseMana = baseMana;
        this.baseAttack = baseAttack;
        this.baseDefense = baseDefense;
        this.baseSpeed = baseSpeed;
        this.skillName = skillName;
        this.skillManaCost = skillManaCost;
        this.skillCooldown = skillCooldown;
    }
}
