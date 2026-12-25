package com.javar.components;

import com.javar.ecs.EntityId;

import java.awt.Color;

/**
 * Procedural animated spell VFX (expanding rings, rotating slashes, rising heal pillars, bursts).
 */
public final class SpellEffect {

    public enum Kind {
        HEAL_AURA,
        HASTE_WIND,
        WHIRLWIND_SLASH,
        INFERNO_NOVA,
        FIRE_BURST,
        LIGHTNING_BURST,
        FROST_BURST,
        ARROW_SPARK
    }

    public final Kind kind;
    public final double duration;
    public final double maxRadius;
    public final Color primaryColor;
    public final Color secondaryColor;
    public final int followEntityId;
    public double elapsed = 0.0;

    public SpellEffect(
            Kind kind,
            double duration,
            double maxRadius,
            Color primaryColor,
            Color secondaryColor,
            int followEntityId
    ) {
        this.kind = kind;
        this.duration = duration;
        this.maxRadius = maxRadius;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.followEntityId = followEntityId;
    }

    public static SpellEffect atPosition(Kind kind, double duration, double maxRadius, Color primary, Color secondary) {
        return new SpellEffect(kind, duration, maxRadius, primary, secondary, EntityId.INVALID);
    }

    public double progress() {
        return Math.max(0.0, Math.min(1.0, elapsed / duration));
    }
}
