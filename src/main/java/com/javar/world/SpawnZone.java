package com.javar.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Region-based monster spawner maintaining a target population with timed respawns.
 */
public final class SpawnZone {

    public final String id;
    public final String templateId;
    public final int centerCol;
    public final int centerRow;
    public final int radiusTiles;
    public final int maxAlive;
    public final double respawnSeconds;

    public final List<Integer> aliveEntities = new ArrayList<>();
    public double respawnTimer = 0.0;

    public SpawnZone(
            String id,
            String templateId,
            int centerCol,
            int centerRow,
            int radiusTiles,
            int maxAlive,
            double respawnSeconds
    ) {
        this.id = id;
        this.templateId = templateId;
        this.centerCol = centerCol;
        this.centerRow = centerRow;
        this.radiusTiles = Math.max(0, radiusTiles);
        this.maxAlive = Math.max(1, maxAlive);
        this.respawnSeconds = Math.max(1.0, respawnSeconds);
    }
}
