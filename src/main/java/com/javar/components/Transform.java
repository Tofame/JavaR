package com.javar.components;

import com.javar.appearance.Direction;

/**
 * World-space position and facing orientation of an entity.
 */
public final class Transform {

    public double x;
    public double y;
    public double prevX;
    public double prevY;
    public Direction facing;

    public Transform(double x, double y, Direction facing) {
        this.x = x;
        this.y = y;
        this.prevX = x;
        this.prevY = y;
        this.facing = facing == null ? Direction.DOWN : facing;
    }
}
