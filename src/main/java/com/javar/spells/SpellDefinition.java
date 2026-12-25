package com.javar.spells;

import com.javar.engine.SoundId;

import java.awt.Color;

/**
 * Immutable spell blueprint supporting targeted strikes, self heals/buffs, and AoE bursts.
 */
public record SpellDefinition(
        String id,
        String name,
        String shortLabel,
        String description,
        SpellTargetMode targetMode,
        int manaCost,
        double cooldown,
        double range,
        int basePower,
        double attackScaling,
        int healAmount,
        int effectId,
        SoundId soundId,
        boolean appliesBurn,
        boolean appliesHaste,
        Color badgeColor
) {
}
