package com.javar.components;

/**
 * Static or 4x3 animated sprite visual metadata.
 */
public final class SpriteVisual {

    public String sheetPath;
    public boolean directionalSheet;
    public int offsetX;
    public int offsetY;
    public int forcedWidth;
    public int forcedHeight;
    public double animTimer;
    public int animRow; // 0 = idle, 1 = walk1, 2 = walk2
    public boolean moving;

    public SpriteVisual(String sheetPath, boolean directionalSheet) {
        this.sheetPath = sheetPath;
        this.directionalSheet = directionalSheet;
    }
}
