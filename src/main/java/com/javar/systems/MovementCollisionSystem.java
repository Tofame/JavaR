package com.javar.systems;

import com.javar.components.Collider;
import com.javar.components.SpriteVisual;
import com.javar.components.Transform;
import com.javar.components.Velocity;
import com.javar.ecs.ComponentStore;
import com.javar.ecs.GameSystem;
import com.javar.ecs.World;
import com.javar.engine.GameConfig;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.world.TileMap;

/**
 * Axis-separated swept movement and collision resolution against tile maps and solid entities,
 * plus 4x3 walk-cycle sprite animation advancement.
 */
public final class MovementCollisionSystem implements GameSystem {

    private static final double WALK_FRAME_INTERVAL = 0.14;

    @Override
    public void update(World world, double dt) {
        SessionState session = world.requireResource(SessionState.class);
        if (session.state != GameState.PLAYING) {
            return;
        }

        TileMap tileMap = world.requireResource(TileMap.class);
        ComponentStore<Collider> colliders = world.store(Collider.class);
        ComponentStore<Transform> transforms = world.store(Transform.class);

        world.forEach(Transform.class, Velocity.class, (entityId, tr, vel) -> {
            tr.prevX = tr.x;
            tr.prevY = tr.y;

            Collider col = colliders.get(entityId);
            boolean moved = false;

            if (vel.vx != 0) {
                double nextX = tr.x + vel.vx * dt;
                if (col == null || !isBlocked(entityId, nextX, tr.y, col, tileMap, colliders, transforms)) {
                    tr.x = nextX;
                    moved = true;
                }
            }

            if (vel.vy != 0) {
                double nextY = tr.y + vel.vy * dt;
                if (col == null || !isBlocked(entityId, tr.x, nextY, col, tileMap, colliders, transforms)) {
                    tr.y = nextY;
                    moved = true;
                }
            }

            SpriteVisual sprite = world.get(entityId, SpriteVisual.class);
            if (sprite != null && sprite.directionalSheet) {
                sprite.moving = moved;
                if (moved) {
                    sprite.animTimer += dt;
                    if (sprite.animTimer >= WALK_FRAME_INTERVAL) {
                        sprite.animTimer -= WALK_FRAME_INTERVAL;
                        sprite.animRow = (sprite.animRow == 1) ? 2 : 1;
                    }
                } else {
                    sprite.animTimer = 0;
                    sprite.animRow = 0;
                }
            }
        });
    }

    private boolean isBlocked(
            int selfId,
            double candidateX,
            double candidateY,
            Collider selfCol,
            TileMap tileMap,
            ComponentStore<Collider> colliders,
            ComponentStore<Transform> transforms
    ) {
        // 1. Tile map bounds + solid tile check across all 4 corners of hitbox
        int tileSize = GameConfig.TILE_SIZE;
        double left = candidateX + selfCol.offsetX;
        double right = left + selfCol.width - 1;
        double top = candidateY + selfCol.offsetY;
        double bottom = top + selfCol.height - 1;

        int minCol = Math.floorDiv((int) Math.floor(left), tileSize);
        int maxCol = Math.floorDiv((int) Math.floor(right), tileSize);
        int minRow = Math.floorDiv((int) Math.floor(top), tileSize);
        int maxRow = Math.floorDiv((int) Math.floor(bottom), tileSize);

        for (int r = minRow; r <= maxRow; r++) {
            for (int c = minCol; c <= maxCol; c++) {
                if (tileMap.isSolid(c, r)) {
                    return true;
                }
            }
        }

        // 2. Solid entity-vs-entity AABB check
        for (int i = 0; i < colliders.size(); i++) {
            int otherId = colliders.entityAt(i);
            if (otherId == selfId) {
                continue;
            }
            Collider otherCol = colliders.valueAt(i);
            if (!otherCol.solid) {
                continue;
            }
            Transform otherTr = transforms.get(otherId);
            if (otherTr == null) {
                continue;
            }
            if (Collider.intersects(candidateX, candidateY, selfCol, otherTr.x, otherTr.y, otherCol)) {
                return true;
            }
        }

        return false;
    }
}
