package com.javar.engine;

/**
 * Smooth-tracking world camera with optional hit-impact screen shake.
 */
public final class Camera {

    public double x;
    public double y;
    public double shakeTime;
    public double shakeMagnitude;
    public double shakeOffsetX;
    public double shakeOffsetY;

    public void addShake(double duration, double magnitude) {
        this.shakeTime = Math.max(this.shakeTime, duration);
        this.shakeMagnitude = Math.max(this.shakeMagnitude, magnitude);
    }

    public int screenX(double worldX) {
        return (int) Math.round(worldX - x + shakeOffsetX);
    }

    public int screenY(double worldY) {
        return (int) Math.round(worldY - y + shakeOffsetY);
    }
}
