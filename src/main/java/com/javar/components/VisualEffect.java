package com.javar.components;

/**
 * Ephemeral animated magic/combat effect entity rendered either below (layer 0) or above (layer 1) entities.
 */
public final class VisualEffect {

    public final int effectId;
    public final double frameInterval;
    public final double duration;
    public final int layer; // 0 = below entities, 1 = above entities
    public final int offsetX;
    public final int offsetY;
    public double elapsed;

    public VisualEffect(int effectId, double frameInterval, double duration, int layer, int offsetX, int offsetY) {
        this.effectId = effectId;
        this.frameInterval = frameInterval;
        this.duration = duration;
        this.layer = layer;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.elapsed = 0.0;
    }
}
