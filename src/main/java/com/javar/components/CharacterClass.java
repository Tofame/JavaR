package com.javar.components;

/**
 * Playable RPG classes with distinct base stats, signature skills, and starting equipment.
 */
public enum CharacterClass {
    WARRIOR(
            "Warrior",
            "Frontline juggernaut with Whirlwind & Earthshatter.",
            210, 80, 14, 7, 235.0,
            "Whirlwind / Earthshatter", 22, 2.8
    ),
    ROGUE(
            "Rogue",
            "Lethal assassin with Shadow Step & Fan of Knives.",
            150, 110, 16, 3, 280.0,
            "Shadow Step / Fan of Knives", 22, 2.6
    ),
    SORCERER(
            "Sorcerer",
            "Arcane nuker with Chain Lightning & Meteor Storm.",
            130, 220, 11, 2, 245.0,
            "Chain Lightning / Meteors", 24, 2.2
    ),
    BOWMAN(
            "Bowman",
            "Ranged marksman with Power Shot & Arrow Volley.",
            155, 130, 13, 4, 265.0,
            "Power Shot / Arrow Volley", 18, 2.0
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
