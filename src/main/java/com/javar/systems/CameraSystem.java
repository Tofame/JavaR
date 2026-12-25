package com.javar.systems;

import com.javar.components.Transform;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.Camera;
import com.javar.engine.GameConfig;
import com.javar.engine.SessionState;
import com.javar.world.TileMap;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Smoothly tracks the player entity, clamps view to map bounds, and decays hit-impact shake.
 */
public final class CameraSystem implements GameSystem {

    private static final double FOLLOW_SMOOTHNESS = 10.0;

    @Override
    public void update(World world, double dt) {
        SessionState session = world.requireResource(SessionState.class);
        Camera camera = world.requireResource(Camera.class);
        TileMap tileMap = world.requireResource(TileMap.class);

        if (world.isAlive(session.playerEntityId)) {
            Transform tr = world.get(session.playerEntityId, Transform.class);
            if (tr != null) {
                double targetX = tr.x + GameConfig.TILE_SIZE * 0.5 - GameConfig.SCREEN_WIDTH * 0.5;
                double targetY = tr.y + GameConfig.TILE_SIZE * 0.5 - GameConfig.SCREEN_HEIGHT * 0.5;

                double maxX = Math.max(0, tileMap.pixelWidth() - GameConfig.SCREEN_WIDTH);
                double maxY = Math.max(0, tileMap.pixelHeight() - GameConfig.SCREEN_HEIGHT);
                targetX = Math.max(0, Math.min(maxX, targetX));
                targetY = Math.max(0, Math.min(maxY, targetY));

                double alpha = Math.min(1.0, FOLLOW_SMOOTHNESS * dt);
                camera.x += (targetX - camera.x) * alpha;
                camera.y += (targetY - camera.y) * alpha;
            }
        }

        if (camera.shakeTime > 0) {
            camera.shakeTime = Math.max(0.0, camera.shakeTime - dt);
            if (camera.shakeTime > 0.0 && camera.shakeMagnitude > 0.0) {
                ThreadLocalRandom rng = ThreadLocalRandom.current();
                double mag = camera.shakeMagnitude;
                camera.shakeOffsetX = rng.nextDouble(-mag, mag);
                camera.shakeOffsetY = rng.nextDouble(-mag, mag);
            } else {
                camera.shakeTime = 0.0;
                camera.shakeMagnitude = 0.0;
                camera.shakeOffsetX = 0.0;
                camera.shakeOffsetY = 0.0;
            }
        }
    }
}
