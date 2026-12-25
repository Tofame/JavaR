package com.javar.world;

import com.javar.engine.GameConfig;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bounds-safe 2D tile map loaded from classpath text maps.
 */
public final class TileMap {

    private final int width;
    private final int height;
    private final int[][] tiles;
    private final Map<Integer, TileDefinition> definitions;

    private TileMap(int width, int height, int[][] tiles, Map<Integer, TileDefinition> definitions) {
        this.width = width;
        this.height = height;
        this.tiles = tiles;
        this.definitions = definitions;
    }

    public static TileMap load(String mapResourcePath) {
        Map<Integer, TileDefinition> defs = new HashMap<>();
        defs.put(0, new TileDefinition(0, null, true, 1.0));
        defs.put(1, new TileDefinition(1, "tiles/1.png", false, 1.0));
        defs.put(2, new TileDefinition(2, "tiles/2.png", false, 1.0));
        defs.put(3, new TileDefinition(3, "tiles/3.png", false, 1.0));
        defs.put(4, new TileDefinition(4, "tiles/4.png", true, 1.0));

        List<int[]> rows = new ArrayList<>();
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(mapResourcePath)) {
            if (is == null) {
                throw new IllegalStateException("Map resource not found: " + mapResourcePath);
            }
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty()) {
                        continue;
                    }
                    String[] parts = trimmed.split("\\s+");
                    int[] row = new int[parts.length];
                    for (int c = 0; c < parts.length; c++) {
                        row[c] = Integer.parseInt(parts[c]);
                    }
                    rows.add(row);
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load tile map: " + mapResourcePath, e);
        }

        int height = rows.size();
        int width = height > 0 ? rows.get(0).length : 0;
        int[][] grid = new int[height][width];
        for (int r = 0; r < height; r++) {
            System.arraycopy(rows.get(r), 0, grid[r], 0, Math.min(width, rows.get(r).length));
        }

        return new TileMap(width, height, grid, defs);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int pixelWidth() {
        return width * GameConfig.TILE_SIZE;
    }

    public int pixelHeight() {
        return height * GameConfig.TILE_SIZE;
    }

    public int tileIdAt(int col, int row) {
        if (col < 0 || row < 0 || col >= width || row >= height) {
            return 0;
        }
        return tiles[row][col];
    }

    public TileDefinition definitionAt(int col, int row) {
        return definitions.getOrDefault(tileIdAt(col, row), definitions.get(0));
    }

    public boolean isSolid(int col, int row) {
        if (col < 0 || row < 0 || col >= width || row >= height) {
            return true; // Bounds check prevents walking off the world
        }
        TileDefinition def = definitions.get(tiles[row][col]);
        return def != null && def.solid();
    }
}
