package com.javar.world;

import com.javar.components.ConditionType;

import java.awt.Color;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registry of all monster archetypes: Slimes (3 elemental variants), Wolves, Bandits, and the Werewolf Boss.
 */
public final class MonsterRegistry {

    private static final Map<String, MonsterTemplate> TEMPLATES = new LinkedHashMap<>();

    static {
        // --- Slimes (vivid color-tinted & bouncy!) ---
        register(new MonsterTemplate(
                "emerald_slime", "Emerald Slime", "monsters/slime.png",
                new Color(70, 235, 115), 1.0,
                75, 10, 2, 105.0, 1.35, 54, 240.0, 420.0, 40, 18,
                false, false, null, true, null
        ));
        register(new MonsterTemplate(
                "venom_slime", "Venom Slime", "monsters/slime.png",
                new Color(165, 75, 245), 1.08,
                105, 13, 3, 115.0, 1.30, 56, 260.0, 440.0, 60, 28,
                false, false, ConditionType.POISON, true, null
        ));
        register(new MonsterTemplate(
                "magma_slime", "Magma Slime", "monsters/slime.png",
                new Color(255, 95, 35), 1.15,
                135, 16, 4, 110.0, 1.35, 58, 270.0, 460.0, 85, 40,
                false, false, ConditionType.FIRE, true, null
        ));

        // --- Wolves (fast pack hunters) ---
        register(new MonsterTemplate(
                "timber_wolf", "Timber Wolf", "procedural:wolf",
                null, 1.05,
                120, 15, 3, 168.0, 1.10, 56, 310.0, 520.0, 75, 32,
                false, false, ConditionType.BLEEDING, false, null
        ));
        register(new MonsterTemplate(
                "dire_wolf", "Dire Wolf", "procedural:dire_wolf",
                null, 1.18,
                185, 20, 5, 182.0, 1.05, 60, 330.0, 560.0, 120, 55,
                false, false, ConditionType.BLEEDING, false, null
        ));

        // --- Bandits (melee & ranged archers) ---
        register(new MonsterTemplate(
                "bandit_cutthroat", "Bandit Cutthroat", "characters/HugeBandit.png",
                new Color(195, 55, 65), 1.0,
                175, 19, 5, 138.0, 1.15, 60, 290.0, 480.0, 110, 65,
                false, false, ConditionType.BLEEDING, false, null
        ));
        register(new MonsterTemplate(
                "bandit_archer", "Bandit Archer", "characters/HugeBandit.png",
                new Color(75, 155, 85), 1.0,
                140, 16, 3, 125.0, 1.45, 275, 340.0, 520.0, 115, 60,
                false, true, null, false, null
        ));

        // --- Werewolf Boss (far wilderness, HUGE HP & epic loot!) ---
        register(new MonsterTemplate(
                "werewolf_boss", "Fenrir, Bloodmoon Alpha", "procedural:werewolf_boss",
                null, 1.55,
                1250, 32, 10, 172.0, 1.05, 78, 380.0, 680.0, 550, 350,
                true, false, ConditionType.BLEEDING, false, "elven_longbow"
        ));
    }

    private MonsterRegistry() {
    }

    private static void register(MonsterTemplate t) {
        TEMPLATES.put(t.id(), t);
    }

    public static MonsterTemplate get(String id) {
        MonsterTemplate t = TEMPLATES.get(id);
        if (t == null) {
            throw new IllegalArgumentException("Unknown monster template: " + id);
        }
        return t;
    }

    public static Map<String, MonsterTemplate> all() {
        return Collections.unmodifiableMap(TEMPLATES);
    }
}
