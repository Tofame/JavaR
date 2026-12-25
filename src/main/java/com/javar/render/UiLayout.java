package com.javar.render;

import com.javar.appearance.OutfitColorPalette;
import com.javar.engine.GameConfig;

import java.awt.Rectangle;

/**
 * Single source of truth for clickable UI rectangles shared between renderers and mouse hit-testing.
 */
public final class UiLayout {

    // Title menu buttons
    public static final Rectangle[] TITLE_BUTTONS = new Rectangle[3];

    // Character creator rows (0..8 = styles + 5 color channels)
    public static final Rectangle[] CREATOR_ROWS = new Rectangle[9];
    public static final Rectangle[] CREATOR_PALETTE_CELLS = new Rectangle[OutfitColorPalette.SIZE];
    public static final Rectangle CREATOR_BTN_CONTINUE = new Rectangle(788, 728, 220, 48);
    public static final Rectangle CREATOR_BTN_BACK = new Rectangle(1022, 728, 174, 48);
    public static final Rectangle CREATOR_BTN_ROT_LEFT = new Rectangle(788, 560, 128, 40);
    public static final Rectangle CREATOR_BTN_ROT_RIGHT = new Rectangle(1068, 560, 128, 40);
    public static final Rectangle CREATOR_BTN_WALK = new Rectangle(926, 560, 132, 40);
    public static final Rectangle CREATOR_BTN_RANDOM = new Rectangle(788, 616, 198, 42);
    public static final Rectangle CREATOR_BTN_RESET_COLOR = new Rectangle(998, 616, 198, 42);

    // Class selection cards + back button
    public static final Rectangle[] CLASS_CARDS = new Rectangle[3];
    public static final Rectangle CLASS_BTN_BACK = new Rectangle(GameConfig.SCREEN_WIDTH / 2 - 120, GameConfig.SCREEN_HEIGHT - 92, 240, 44);

    // In-game HUD action hotbar (7 buttons)
    public static final int HOTBAR_W = 728;
    public static final int HOTBAR_H = 58;
    public static final int HOTBAR_X = (GameConfig.SCREEN_WIDTH - HOTBAR_W) / 2;
    public static final int HOTBAR_Y = GameConfig.SCREEN_HEIGHT - HOTBAR_H - 14;
    public static final Rectangle[] HOTBAR_SLOTS = new Rectangle[7];

    // Inventory & Equipment panel
    public static final int INV_X = 110;
    public static final int INV_Y = 80;
    public static final int INV_W = GameConfig.SCREEN_WIDTH - 220;
    public static final int INV_H = GameConfig.SCREEN_HEIGHT - 160;
    public static final Rectangle[] INV_EQUIP_SLOTS = new Rectangle[6];
    public static final Rectangle[] INV_BAG_SLOTS = new Rectangle[9];
    public static final Rectangle INV_BTN_CLOSE = new Rectangle(INV_X + INV_W - 116, INV_Y + 18, 92, 34);

    // Pause / Game Over modal buttons
    public static final Rectangle PAUSE_BTN_RESUME = new Rectangle(GameConfig.SCREEN_WIDTH / 2 - 220, GameConfig.SCREEN_HEIGHT / 2 + 24, 200, 48);
    public static final Rectangle PAUSE_BTN_TITLE = new Rectangle(GameConfig.SCREEN_WIDTH / 2 + 20, GameConfig.SCREEN_HEIGHT / 2 + 24, 200, 48);
    public static final Rectangle GAMEOVER_BTN_RESPAWN = new Rectangle(GameConfig.SCREEN_WIDTH / 2 - 220, GameConfig.SCREEN_HEIGHT / 2 + 24, 200, 48);
    public static final Rectangle GAMEOVER_BTN_TITLE = new Rectangle(GameConfig.SCREEN_WIDTH / 2 + 20, GameConfig.SCREEN_HEIGHT / 2 + 24, 200, 48);

    static {
        int cx = GameConfig.SCREEN_WIDTH / 2;
        for (int i = 0; i < 3; i++) {
            TITLE_BUTTONS[i] = new Rectangle(cx - 210, 366 + i * 58, 420, 46);
        }

        for (int i = 0; i < 9; i++) {
            CREATOR_ROWS[i] = new Rectangle(64, 140 + i * 36, 648, 32);
        }

        int palX = 76;
        int palY = 508;
        int cellW = 32;
        int cellH = 26;
        for (int r = 0; r < OutfitColorPalette.ROWS; r++) {
            for (int c = 0; c < OutfitColorPalette.COLS; c++) {
                CREATOR_PALETTE_CELLS[r * OutfitColorPalette.COLS + c] =
                        new Rectangle(palX + c * cellW, palY + r * cellH, cellW - 2, cellH - 2);
            }
        }

        int cardW = 350;
        int cardH = 440;
        int gap = 36;
        int startX = (GameConfig.SCREEN_WIDTH - (cardW * 3 + gap * 2)) / 2;
        for (int i = 0; i < 3; i++) {
            CLASS_CARDS[i] = new Rectangle(startX + i * (cardW + gap), 185, cardW, cardH);
        }

        int slotW = HOTBAR_W / HOTBAR_SLOTS.length;
        for (int i = 0; i < HOTBAR_SLOTS.length; i++) {
            HOTBAR_SLOTS[i] = new Rectangle(HOTBAR_X + i * slotW, HOTBAR_Y, slotW, HOTBAR_H);
        }

        int eqX = INV_X + 28 + 235;
        int topY = INV_Y + 72;
        for (int i = 0; i < INV_EQUIP_SLOTS.length; i++) {
            INV_EQUIP_SLOTS[i] = new Rectangle(eqX, topY + 42 + i * 52, 280, 44);
        }

        int bagX = eqX + 310;
        int bagW = INV_X + INV_W - bagX - 28;
        for (int i = 0; i < INV_BAG_SLOTS.length; i++) {
            INV_BAG_SLOTS[i] = new Rectangle(bagX, topY + 42 + i * 48, bagW, 42);
        }
    }

    private UiLayout() {
    }
}
