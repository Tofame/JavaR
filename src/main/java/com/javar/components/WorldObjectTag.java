package com.javar.components;

/**
 * Interactive world object metadata (doors, chests, portals, props).
 */
public final class WorldObjectTag {

    public enum Kind {
        DOOR,
        CHEST,
        PORTAL,
        PROP
    }

    public final Kind kind;
    public boolean opened;
    public String lootItemId;
    public int lootQuantity;
    public int portalTargetCol;
    public int portalTargetRow;

    public WorldObjectTag(Kind kind) {
        this.kind = kind;
    }
}
