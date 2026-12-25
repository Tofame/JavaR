package com.javar.components;

import com.javar.appearance.Direction;

/**
 * AI state machine parameters for NPCs and Monsters.
 */
public final class AiBrain {

    public enum Behavior {
        IDLE,
        WANDER,
        CHASE_AND_ATTACK
    }

    public Behavior behavior;
    public double homeX;
    public double homeY;
    public double aggroRange;
    public double leashRange;
    public double decisionTimer;
    public Direction currentDir = Direction.DOWN;
    public boolean moving = false;

    public AiBrain(Behavior behavior, double homeX, double homeY, double aggroRange, double leashRange) {
        this.behavior = behavior;
        this.homeX = homeX;
        this.homeY = homeY;
        this.aggroRange = aggroRange;
        this.leashRange = leashRange;
        this.decisionTimer = 1.0;
    }
}
