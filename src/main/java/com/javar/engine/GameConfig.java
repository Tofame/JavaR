package com.javar.engine;

/**
 * Global engine constants and display configuration.
 */
public final class GameConfig {

    public static final String TITLE = "JavaR — ECS RPG Engine";

    public static final int ORIGINAL_TILE_SIZE = 32;
    public static final int SCALE = 2;
    public static final int TILE_SIZE = ORIGINAL_TILE_SIZE * SCALE; // 64 px

    public static final int SCREEN_COLS = 20;
    public static final int SCREEN_ROWS = 14;
    public static final int SCREEN_WIDTH = SCREEN_COLS * TILE_SIZE;   // 1280 px
    public static final int SCREEN_HEIGHT = SCREEN_ROWS * TILE_SIZE;  // 896 px

    public static final int TARGET_TPS = 60;
    public static final double FIXED_DT = 1.0 / TARGET_TPS;
    public static final double MAX_FRAME_DT = 0.1;

    private GameConfig() {
    }
}
