package com.javar.components;

import java.awt.Color;

/**
 * Floating combat/heal/XP popup text entity that rises and fades out over time.
 */
public final class FloatingText {

    public final String text;
    public final Color color;
    public final double duration;
    public final double riseSpeed;
    public double elapsed;

    public FloatingText(String text, Color color, double duration, double riseSpeed) {
        this.text = text;
        this.color = color;
        this.duration = duration;
        this.riseSpeed = riseSpeed;
        this.elapsed = 0.0;
    }
}
