package com.javar.spells;

import com.javar.engine.SoundId;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry of all castable spells available for the customizable action bar.
 */
public final class SpellRegistry {

    private static final Map<String, SpellDefinition> SPELLS = new LinkedHashMap<>();

    static {
        register(new SpellDefinition(
                "light_heal", "Light Heal", "Heal",
                "Restores 50 HP immediately.",
                SpellTargetMode.SELF,
                15, 1.5, 0, 0, 0.0, 50,
                5, SoundId.SFX_POWERUP, false, false,
                new Color(70, 220, 140)
        ));
        register(new SpellDefinition(
                "great_heal", "Great Heal", "Gr.Heal",
                "Restores 135 HP immediately.",
                SpellTargetMode.SELF,
                38, 4.0, 0, 0, 0.0, 135,
                5, SoundId.SFX_POWERUP, false, false,
                new Color(45, 240, 110)
        ));
        register(new SpellDefinition(
                "flame_strike", "Flame Strike", "Flame",
                "Blasts locked target with fire & burn DoT.",
                SpellTargetMode.LOCKED_TARGET,
                20, 1.8, 300, 14, 1.35, 0,
                0, SoundId.SFX_BURNING, true, false,
                new Color(255, 125, 45)
        ));
        register(new SpellDefinition(
                "energy_bolt", "Energy Bolt", "Bolt",
                "Fast ranged arcane strike on locked target.",
                SpellTargetMode.LOCKED_TARGET,
                16, 1.3, 330, 12, 1.20, 0,
                5, SoundId.SFX_PARRY, false, false,
                new Color(95, 185, 255)
        ));
        register(new SpellDefinition(
                "whirlwind", "Whirlwind", "Cleave",
                "360° melee cleave hitting all nearby foes.",
                SpellTargetMode.AOE_SELF,
                25, 3.0, 140, 10, 1.75, 0,
                5, SoundId.SFX_HIT_MONSTER, false, false,
                new Color(235, 195, 85)
        ));
        register(new SpellDefinition(
                "inferno_nova", "Inferno Nova", "Nova",
                "Erupts in fire around you, burning nearby foes.",
                SpellTargetMode.AOE_SELF,
                40, 4.8, 190, 20, 1.55, 0,
                0, SoundId.SFX_BURNING, true, false,
                new Color(240, 72, 72)
        ));
        register(new SpellDefinition(
                "swift_haste", "Swift Haste", "Haste",
                "Boosts movement speed by +45% for 6s.",
                SpellTargetMode.SELF,
                20, 6.0, 0, 0, 0.0, 0,
                5, SoundId.SFX_POWERUP, false, true,
                new Color(185, 120, 255)
        ));
        register(new SpellDefinition(
                "power_shot", "Power Shot", "PwrShot",
                "Piercing fire-tipped arrow with high crit burst.",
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
