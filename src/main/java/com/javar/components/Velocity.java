package com.javar.components;

/**
 * Linear velocity and movement speed parameters (pixels per second).
 */
public final class Velocity {

    public double vx;
    public double vy;
    public double baseSpeed;
    public double speedMultiplier = 1.0;

    public Velocity(double baseSpeed) {
        this.baseSpeed = baseSpeed;
    }

    public double effectiveSpeed() {
        return Math.max(0.0, baseSpeed * speedMultiplier);
    }
}
