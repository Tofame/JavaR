package com.javar.components;

import com.javar.ecs.EntityId;

/**
 * Flying arrow, spinning throwing dagger, or magic bolt entity.
 */
public final class Projectile {

    public enum Kind {
        ARROW,
        FLAME_ARROW,
        FROST_ARROW,
        THROWING_DAGGER,
        FIREBOLT,
        ENERGY_BOLT
    }

    public final Kind kind;
    public final int ownerId;
    public final Faction ownerFaction;
    public final double vx;
    public final double vy;
    public final double maxRange;
    public final int damage;
    public final boolean critical;
    public final boolean appliesBurn;
    public final boolean appliesSlow;
    public final boolean appliesBleed;
    public final boolean piercing;
    public int targetEntityId = EntityId.INVALID;
    public double traveled = 0.0;
    public double spinAngle = 0.0;

    public Projectile(
            Kind kind,
            int ownerId,
            Faction ownerFaction,
            double vx,
            double vy,
            double maxRange,
            int damage,
            boolean critical,
            boolean appliesBurn,
            boolean appliesSlow,
            boolean appliesBleed,
            boolean piercing
    ) {
        this.kind = kind;
        this.ownerId = ownerId;
        this.ownerFaction = ownerFaction;
        this.vx = vx;
        this.vy = vy;
        this.maxRange = maxRange;
        this.damage = damage;
        this.critical = critical;
        this.appliesBurn = appliesBurn;
        this.appliesSlow = appliesSlow;
        this.appliesBleed = appliesBleed;
        this.piercing = piercing;
    }

    public Projectile(
            Kind kind,
            int ownerId,
            Faction ownerFaction,
            double vx,
            double vy,
            double maxRange,
            int damage,
            boolean critical,
            boolean appliesBurn,
            boolean appliesSlow,
            boolean piercing
    ) {
        this(kind, ownerId, ownerFaction, vx, vy, maxRange, damage, critical, appliesBurn, appliesSlow, false, piercing);
    }
}
