package com.javar.systems;

import com.javar.components.SpellEffect;
import com.javar.components.Transform;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.GameConfig;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.world.MonsterFactory;
import com.javar.world.SpawnZone;
import com.javar.world.TileMap;

import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Maintains active monster populations across {@link SpawnZone}s with timed respawning
 * and safe walkable tile placement.
 */
public final class SpawnSystem implements GameSystem {

    private static final double MIN_PLAYER_RESPAWN_DIST = 140.0;

    @Override
    public void update(World world, double dt) {
        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING) {
            return;
        }
        TileMap map = world.getResource(TileMap.class);
        Transform playerTr = world.isAlive(session.playerEntityId)
                ? world.get(session.playerEntityId, Transform.class)
                : null;

        for (SpawnZone zone : session.spawnZones) {
            // Prune dead entities
            zone.aliveEntities.removeIf(id -> !world.isAlive(id));

            if (zone.aliveEntities.size() >= zone.maxAlive) {
                zone.respawnTimer = zone.respawnSeconds;
                continue;
            }

            zone.respawnTimer -= dt;
            if (zone.respawnTimer <= 0) {
                int[] tile = pickWalkableTile(zone, map, playerTr);
                if (tile != null) {
                    int spawnedId = MonsterFactory.spawnMonster(world, zone.templateId, tile[0], tile[1]);
                    zone.aliveEntities.add(spawnedId);
                    EntitySpawners.spawnSpellEffect(
                            world,
                            SpellEffect.Kind.SHADOW_CLONE,
                            tile[0] * GameConfig.TILE_SIZE + GameConfig.TILE_SIZE * 0.5,
                            tile[1] * GameConfig.TILE_SIZE + GameConfig.TILE_SIZE * 0.5,
                            0.45,
                            36,
                            new Color(145, 220, 170),
                            new Color(60, 110, 80),
                            -1
                    );
                    zone.respawnTimer = zone.respawnSeconds;
                } else {
                    zone.respawnTimer = 2.0; // retry shortly if player standing right on spot
                }
            }
        }
    }

    /**
     * Populates all spawn zones immediately on world startup.
     */
    public static void populateInitialSpawns(World world, SessionState session) {
        TileMap map = world.getResource(TileMap.class);
        for (SpawnZone zone : session.spawnZones) {
            zone.aliveEntities.clear();
            for (int i = 0; i < zone.maxAlive; i++) {
                int[] tile = pickWalkableTile(zone, map, null);
                if (tile != null) {
                    int id = MonsterFactory.spawnMonster(world, zone.templateId, tile[0], tile[1]);
                    zone.aliveEntities.add(id);
                }
            }
            zone.respawnTimer = zone.respawnSeconds;
        }
    }

    private static int[] pickWalkableTile(SpawnZone zone, TileMap map, Transform avoidPlayer) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 12; attempt++) {
            int dx = zone.radiusTiles > 0 ? rng.nextInt(-zone.radiusTiles, zone.radiusTiles + 1) : 0;
            int dy = zone.radiusTiles > 0 ? rng.nextInt(-zone.radiusTiles, zone.radiusTiles + 1) : 0;
            int col = zone.centerCol + dx;
            int row = zone.centerRow + dy;
            if (map != null && map.isSolid(col, row)) {
                continue;
            }
            if (avoidPlayer != null) {
                double px = col * GameConfig.TILE_SIZE;
                double py = row * GameConfig.TILE_SIZE;
                if (Math.hypot(px - avoidPlayer.x, py - avoidPlayer.y) < MIN_PLAYER_RESPAWN_DIST) {
                    continue;
                }
            }
            return new int[]{col, row};
        }
        return null;
    }
}
