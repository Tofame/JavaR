package com.javar.components;

/**
 * Playable RPG classes with distinct base stats, special skills, and starting gear.
 */
public enum CharacterClass {
    WARRIOR(
            "Warrior",
            "High vitality & armor. Skill [Q]: Whirlwind Cleave",
            200, 80, 14, 6, 235.0,
            "Whirlwind", 25, 3.0
    ),
    ROGUE(
            "Rogue",
            "Fast dual-wielder with high burst. Skill [Q]: Shadow Flurry",
            145, 110, 16, 3, 285.0,
            "Shadow Flurry", 25, 2.2
    ),
    SORCERER(
            "Sorcerer",
            "High mana & AoE fire nova. Skill [Q]: Inferno Nova",
            125, 200, 11, 2, 245.0,
            "Inferno Nova", 35, 2.8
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
