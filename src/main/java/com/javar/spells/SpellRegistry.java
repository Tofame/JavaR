package com.javar.spells;

import com.javar.engine.SoundId;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry of distinct, high-impact class spells and shared utility spells.
 */
public final class SpellRegistry {

    private static final Map<String, SpellDefinition> SPELLS = new LinkedHashMap<>();

    static {
        // Shared Utility
        register(new SpellDefinition(
                "light_heal", "Light Heal", "Heal",
                "Restores 55 HP with a radiant aura.",
                SpellTargetMode.SELF,
                15, 1.5, 0, 0, 0.0, 55,
                5, SoundId.SFX_POWERUP, false, false,
                new Color(70, 225, 140)
        ));
        register(new SpellDefinition(
                "swift_haste", "Swift Haste", "Haste",
                "Boosts movement speed by +45% for 6s.",
                SpellTargetMode.SELF,
                20, 6.0, 0, 0, 0.0, 0,
                5, SoundId.SFX_POWERUP, false, true,
                new Color(185, 120, 255)
        ));

        // Warrior Signatures
        register(new SpellDefinition(
                "whirlwind", "Whirlwind", "Cleave",
                "360° dual-blade cyclone slashing all nearby foes.",
                SpellTargetMode.AOE_SELF,
                22, 2.8, 145, 12, 1.75, 0,
                5, SoundId.SFX_HIT_MONSTER, false, false,
                new Color(245, 195, 75)
        ));
        register(new SpellDefinition(
                "earthshatter", "Earthshatter", "Shatter",
                "Slams the ground, dealing AoE damage & stunning foes for 1.5s.",
                SpellTargetMode.AOE_SELF,
                30, 4.5, 175, 18, 1.60, 0,
                5, SoundId.SFX_PARRY, false, false,
                new Color(225, 145, 65)
        ));

        // Rogue Signatures
        register(new SpellDefinition(
                "shadow_step", "Shadow Step", "ShdwStep",
                "Blinks behind locked target for a guaranteed critical cross-slash.",
                SpellTargetMode.LOCKED_TARGET,
                22, 3.0, 290, 20, 2.05, 0,
                5, SoundId.SFX_PARRY, false, false,
                new Color(180, 75, 245)
        ));
        register(new SpellDefinition(
                "fan_of_knives", "Fan of Knives", "Knives",
                "Hurls 7 spinning daggers in a wide arc, inflicting Bleeding.",
                SpellTargetMode.LOCKED_TARGET,
                24, 2.6, 260, 9, 1.15, 0,
                5, SoundId.SFX_HIT_MONSTER, false, false,
                new Color(230, 70, 95)
        ));

        // Sorcerer Signatures
        register(new SpellDefinition(
                "chain_lightning", "Chain Lightning", "Ch.Bolt",
                "Arcs crackling lightning across up to 4 enemies!",
                SpellTargetMode.LOCKED_TARGET,
                24, 2.2, 340, 20, 1.55, 0,
                5, SoundId.SFX_PARRY, false, false,
                new Color(90, 200, 255)
        ));
        register(new SpellDefinition(
                "meteor_storm", "Meteor Storm", "Meteors",
                "Calls down 3 blazing meteors that scorch & burn foes in an area.",
                SpellTargetMode.LOCKED_TARGET,
                38, 4.5, 340, 24, 1.70, 0,
                0, SoundId.SFX_BURNING, true, false,
                new Color(255, 95, 40)
        ));

        // Bowman Signatures
        register(new SpellDefinition(
                "power_shot", "Power Shot", "PwrShot",
                "Piercing flame-tipped arrow with high crit burst.",
                SpellTargetMode.LOCKED_TARGET,
                18, 2.0, 390, 18, 1.65, 0,
                0, SoundId.SFX_PARRY, true, false,
                new Color(255, 180, 65)
        ));
        register(new SpellDefinition(
                "arrow_volley", "Arrow Volley", "Volley",
                "Unleashes a 5-arrow fan toward your target.",
                SpellTargetMode.LOCKED_TARGET,
                26, 3.2, 350, 10, 1.15, 0,
                0, SoundId.SFX_PARRY, false, false,
                new Color(130, 230, 120)
        ));
    }

    private SpellRegistry() {
    }

    private static void register(SpellDefinition spell) {
        SPELLS.put(spell.id(), spell);
    }

    public static SpellDefinition get(String id) {
        return SPELLS.get(id);
    }

    public static List<SpellDefinition> all() {
        return Collections.unmodifiableList(new ArrayList<>(SPELLS.values()));
    }
}
