package com.javar.render;

import com.javar.appearance.OutfitColorPalette;
import com.javar.engine.GameConfig;

import java.awt.Rectangle;

/**
 * Single source of truth for clickable UI rectangles shared between renderers and mouse hit-testing.
 */
public final class UiLayout {

    // Title menu buttons (New Adventure, Quick Start, Options, Exit)
    public static final Rectangle[] TITLE_BUTTONS = new Rectangle[4];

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

    // In-game HUD Spell/Action bar (8 customizable slots + 3 utility buttons)
    public static final int SPELL_SLOT_W = 90;
    public static final int SPELL_SLOT_H = 62;
    public static final int SPELL_SLOT_GAP = 5;
    public static final int HOTBAR_W = 8 * SPELL_SLOT_W + 7 * SPELL_SLOT_GAP + 14;
    public static final int HOTBAR_H = SPELL_SLOT_H + 14;
    public static final int HOTBAR_X = (GameConfig.SCREEN_WIDTH - HOTBAR_W) / 2 - 110;
    public static final int HOTBAR_Y = GameConfig.SCREEN_HEIGHT - HOTBAR_H - 12;
    public static final Rectangle[] SPELL_BAR_SLOTS = new Rectangle[8];
    public static final Rectangle HUD_BTN_GEAR = new Rectangle(HOTBAR_X + HOTBAR_W + 8, HOTBAR_Y + 7, 68, SPELL_SLOT_H);
    public static final Rectangle HUD_BTN_MUTE = new Rectangle(HOTBAR_X + HOTBAR_W + 82, HOTBAR_Y + 7, 68, SPELL_SLOT_H);
    public static final Rectangle HUD_BTN_OPTIONS = new Rectangle(HOTBAR_X + HOTBAR_W + 156, HOTBAR_Y + 7, 68, SPELL_SLOT_H);

    // Top-right Battle List panel (up to 6 nearby monsters)
    public static final int BATTLE_LIST_X = GameConfig.SCREEN_WIDTH - 236;
    public static final int BATTLE_LIST_Y = 16;
    public static final int BATTLE_LIST_W = 220;
    public static final Rectangle[] BATTLE_LIST_ROWS = new Rectangle[6];

    // Top-center Target Frame clear button
    public static final Rectangle TARGET_CLEAR_BTN = new Rectangle(GameConfig.SCREEN_WIDTH / 2 + 114, 22, 24, 24);

    // Inventory & Equipment panel
    public static final int INV_X = 110;
    public static final int INV_Y = 80;
    public static final int INV_W = GameConfig.SCREEN_WIDTH - 220;
    public static final int INV_H = GameConfig.SCREEN_HEIGHT - 160;
    public static final Rectangle[] INV_EQUIP_SLOTS = new Rectangle[6];
    public static final Rectangle[] INV_BAG_SLOTS = new Rectangle[9];
    public static final Rectangle INV_BTN_CLOSE = new Rectangle(INV_X + INV_W - 116, INV_Y + 18, 92, 34);

    // Pause / Game Over modal buttons
    public static final Rectangle PAUSE_BTN_RESUME = new Rectangle(GameConfig.SCREEN_WIDTH / 2 - 310, GameConfig.SCREEN_HEIGHT / 2 + 24, 190, 48);
    public static final Rectangle PAUSE_BTN_OPTIONS = new Rectangle(GameConfig.SCREEN_WIDTH / 2 - 95, GameConfig.SCREEN_HEIGHT / 2 + 24, 190, 48);
    public static final Rectangle PAUSE_BTN_TITLE = new Rectangle(GameConfig.SCREEN_WIDTH / 2 + 120, GameConfig.SCREEN_HEIGHT / 2 + 24, 190, 48);
    public static final Rectangle GAMEOVER_BTN_RESPAWN = new Rectangle(GameConfig.SCREEN_WIDTH / 2 - 220, GameConfig.SCREEN_HEIGHT / 2 + 24, 200, 48);
    public static final Rectangle GAMEOVER_BTN_TITLE = new Rectangle(GameConfig.SCREEN_WIDTH / 2 + 20, GameConfig.SCREEN_HEIGHT / 2 + 24, 200, 48);

    // Options screen layout
    public static final int OPT_X = 240;
    public static final int OPT_Y = 110;
    public static final int OPT_W = GameConfig.SCREEN_WIDTH - 480;
    public static final int OPT_H = GameConfig.SCREEN_HEIGHT - 220;
    public static final Rectangle[] OPTIONS_ROWS = new Rectangle[7];
    public static final Rectangle OPT_BTN_APPLY = new Rectangle(OPT_X + 44, OPT_Y + OPT_H - 76, 220, 48);
    public static final Rectangle OPT_BTN_RESET = new Rectangle(OPT_X + OPT_W / 2 - 110, OPT_Y + OPT_H - 76, 220, 48);
    public static final Rectangle OPT_BTN_BACK = new Rectangle(OPT_X + OPT_W - 264, OPT_Y + OPT_H - 76, 220, 48);

    static {
        int cx = GameConfig.SCREEN_WIDTH / 2;
        for (int i = 0; i < TITLE_BUTTONS.length; i++) {
            TITLE_BUTTONS[i] = new Rectangle(cx - 210, 354 + i * 56, 420, 46);
        }

        for (int i = 0; i < OPTIONS_ROWS.length; i++) {
            OPTIONS_ROWS[i] = new Rectangle(OPT_X + 44, OPT_Y + 96 + i * 64, OPT_W - 88, 52);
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

        for (int i = 0; i < SPELL_BAR_SLOTS.length; i++) {
            SPELL_BAR_SLOTS[i] = new Rectangle(
                    HOTBAR_X + 8 + i * (SPELL_SLOT_W + SPELL_SLOT_GAP),
                    HOTBAR_Y + 7,
                    SPELL_SLOT_W,
                    SPELL_SLOT_H
            );
        }

        for (int i = 0; i < BATTLE_LIST_ROWS.length; i++) {
            BATTLE_LIST_ROWS[i] = new Rectangle(BATTLE_LIST_X + 10, BATTLE_LIST_Y + 34 + i * 38, BATTLE_LIST_W - 20, 34);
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
