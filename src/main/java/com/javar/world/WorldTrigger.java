package com.javar.world;

import com.javar.appearance.Direction;

/**
 * Tile-based world event trigger (teleport, hazard pit, healing fountain).
 */
public final class WorldTrigger {

    public enum Kind {
        TELEPORT,
        DAMAGE_PIT,
        HEALING_POOL
    }

    private final int tileCol;
    private final int tileRow;
    private final Direction requiredDirection; // null = any direction
    private final boolean requireInteract;
    private final boolean oneTime;
    private final Kind kind;
    private final int targetCol;
    private final int targetRow;
    private boolean triggered;

    public WorldTrigger(
            int tileCol,
            int tileRow,
            Direction requiredDirection,
            boolean requireInteract,
            boolean oneTime,
            Kind kind,
            int targetCol,
            int targetRow
    ) {
        this.tileCol = tileCol;
        this.tileRow = tileRow;
        this.requiredDirection = requiredDirection;
        this.requireInteract = requireInteract;
        this.oneTime = oneTime;
        this.kind = kind;
        this.targetCol = targetCol;
        this.targetRow = targetRow;
        this.triggered = false;
    }

    public int tileCol() {
        return tileCol;
    }

    public int tileRow() {
        return tileRow;
    }

    public Direction requiredDirection() {
        return requiredDirection;
    }

    public boolean requireInteract() {
        return requireInteract;
    }

    public boolean oneTime() {
        return oneTime;
    }

    public Kind kind() {
        return kind;
    }

    public int targetCol() {
        return targetCol;
    }

    public int targetRow() {
        return targetRow;
    }

    public boolean isTriggered() {
        return triggered;
    }

    public void markTriggered() {
        this.triggered = true;
    }
}
