package com.javar.appearance;

/**
 * Cardinal facing directions aligned with the 4-column character sprite sheet layout:
 * column 0 = UP, column 1 = RIGHT, column 2 = DOWN, column 3 = LEFT.
 */
public enum Direction {
    UP(0, 0, -1),
    RIGHT(1, 1, 0),
    DOWN(2, 0, 1),
    LEFT(3, -1, 0);

    private final int sheetColumn;
    private final int dx;
    private final int dy;

    Direction(int sheetColumn, int dx, int dy) {
        this.sheetColumn = sheetColumn;
        this.dx = dx;
        this.dy = dy;
    }

    public int sheetColumn() {
        return sheetColumn;
    }

    public int dx() {
        return dx;
    }

    public int dy() {
        return dy;
    }

    public Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
    }

    public Direction rotateClockwise() {
        return switch (this) {
            case UP -> RIGHT;
            case RIGHT -> DOWN;
            case DOWN -> LEFT;
            case LEFT -> UP;
        };
    }

    public Direction rotateCounterClockwise() {
        return switch (this) {
            case UP -> LEFT;
            case LEFT -> DOWN;
            case DOWN -> RIGHT;
            case RIGHT -> UP;
        };
    }
}
