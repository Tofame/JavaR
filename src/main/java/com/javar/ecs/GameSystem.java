package com.javar.ecs;

/**
 * Pure logic processor operating on components stored in a {@link World}.
 */
@FunctionalInterface
public interface GameSystem {

    void update(World world, double dt);
}
