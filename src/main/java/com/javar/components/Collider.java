package com.javar.components;

/**
 * Axis-aligned bounding box relative to an entity's {@link Transform} origin.
 */
public final class Collider {

    public int offsetX;
    public int offsetY;
    public int width;
    public int height;
    public boolean solid;

    public Collider(int offsetX, int offsetY, int width, int height, boolean solid) {
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.width = width;
        this.height = height;
        this.solid = solid;
    }

    public static boolean intersects(
            double ax, double ay, Collider a,
            double bx, double by, Collider b
    ) {
        double al = ax + a.offsetX;
        double at = ay + a.offsetY;
        double ar = al + a.width;
        double ab = at + a.height;

        double bl = bx + b.offsetX;
        double bt = by + b.offsetY;
        double br = bl + b.width;
        double bb = bt + b.height;

        return al < br && ar > bl && at < bb && ab > bt;
    }

    public static boolean intersectsBox(
            double ax, double ay, Collider a,
            double bx, double by, double bw, double bh
    ) {
        double al = ax + a.offsetX;
        double at = ay + a.offsetY;
        return al < bx + bw && al + a.width > bx && at < by + bh && at + a.height > by;
    }
}
