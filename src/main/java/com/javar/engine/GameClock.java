package com.javar.engine;

/**
 * Fixed-timestep simulation clock (decoupled from render framerate).
 */
public final class GameClock {

    public double elapsedSeconds = 0.0;
    public long tickCount = 0;

    public void advance(double dt) {
        elapsedSeconds += dt;
        tickCount++;
    }

    public void reset() {
        elapsedSeconds = 0.0;
        tickCount = 0;
    }
}
