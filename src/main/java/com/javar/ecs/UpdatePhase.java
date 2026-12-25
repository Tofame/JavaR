package com.javar.ecs;

/**
 * Ordered execution phases within a single fixed-timestep {@link World#update(double)} tick.
 */
public enum UpdatePhase {
    INPUT,
    AI,
    MOVEMENT,
    COLLISION,
    INTERACTION,
    COMBAT,
    CONDITIONS,
    EFFECTS,
    LIFECYCLE,
    CAMERA
}
