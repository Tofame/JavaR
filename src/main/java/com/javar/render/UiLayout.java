package com.javar.render;

import com.javar.appearance.OutfitColorPalette;
import com.javar.engine.GameConfig;
import com.javar.items.EquipmentSlot;

import java.awt.Rectangle;
import java.util.EnumMap;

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

    // Class selection cards (4 classes: Warrior, Rogue, Sorcerer, Bowman) + back button
    public static final Rectangle[] CLASS_CARDS = new Rectangle[4];
    public static final Rectangle CLASS_BTN_BACK = new Rectangle(GameConfig.SCREEN_WIDTH / 2 - 120, GameConfig.SCREEN_HEIGHT - 92, 240, 44);

    // Always-visible Right Sidebar (x = 1036..1280)
    public static final int SIDEBAR_X = 1036;
    public static final int SIDEBAR_W = GameConfig.SCREEN_WIDTH - SIDEBAR_X; // 244 px
    public static final Rectangle SIDEBAR_BOUNDS = new Rectangle(SIDEBAR_X, 0, SIDEBAR_W, GameConfig.SCREEN_HEIGHT);

    // 1. Right Sidebar — 3x4 Equipment Doll (10 slots)
    public static final EnumMap<EquipmentSlot, Rectangle> SIDEBAR_DOLL_SLOTS = new EnumMap<>(EquipmentSlot.class);
    public static final EquipmentSlot[] DOLL_SLOT_ORDER = EquipmentSlot.values();

    // 2. Right Sidebar — Open Backpack Container (4x3 = 12 slots)
    public static final int BAG_PANEL_X = SIDEBAR_X + 10;
    public static final int BAG_PANEL_Y = 316;
    public static final int BAG_PANEL_W = SIDEBAR_W - 20;
    public static final int BAG_PANEL_H = 224;
    public static final Rectangle[] SIDEBAR_BAG_SLOTS = new Rectangle[12];
    public static final Rectangle BAG_BTN_UP = new Rectangle(BAG_PANEL_X + BAG_PANEL_W - 64, BAG_PANEL_Y + 6, 36, 22);
    public static final Rectangle BAG_BTN_CLOSE = new Rectangle(BAG_PANEL_X + BAG_PANEL_W - 24, BAG_PANEL_Y + 6, 20, 22);

    // 3. Right Sidebar — Battle List (up to 6 nearby monsters)
    public static final int BATTLE_LIST_X = SIDEBAR_X + 10;
    public static final int BATTLE_LIST_Y = 550;
    public static final int BATTLE_LIST_W = SIDEBAR_W - 20;
    public static final Rectangle[] BATTLE_LIST_ROWS = new Rectangle[6];

    // Bottom-Center 6-Slot Spell/Action Bar (centered in playable left area 0..1036)
    public static final int SPELL_SLOT_W = 96;
    public static final int SPELL_SLOT_H = 62;
    public static final int SPELL_SLOT_GAP = 6;
    public static final int HOTBAR_W = 6 * SPELL_SLOT_W + 5 * SPELL_SLOT_GAP + 14;
    public static final int HOTBAR_H = SPELL_SLOT_H + 14;
    public static final int HOTBAR_X = (SIDEBAR_X - HOTBAR_W) / 2 - 106;
    public static final int HOTBAR_Y = GameConfig.SCREEN_HEIGHT - HOTBAR_H - 12;
    public static final Rectangle[] SPELL_BAR_SLOTS = new Rectangle[6];
    public static final Rectangle HUD_BTN_STATS = new Rectangle(HOTBAR_X + HOTBAR_W + 8, HOTBAR_Y + 7, 66, SPELL_SLOT_H);
    public static final Rectangle HUD_BTN_MUTE = new Rectangle(HOTBAR_X + HOTBAR_W + 80, HOTBAR_Y + 7, 66, SPELL_SLOT_H);
    public static final Rectangle HUD_BTN_OPTIONS = new Rectangle(HOTBAR_X + HOTBAR_W + 152, HOTBAR_Y + 7, 66, SPELL_SLOT_H);

    // Top-center Target Frame clear button (centered in playable area)
    public static final Rectangle TARGET_CLEAR_BTN = new Rectangle(SIDEBAR_X / 2 + 114, 22, 24, 24);

    // Keep legacy modal constants referenced by ScreenRenderer if needed
    public static final int INV_X = 96;
    public static final int INV_Y = 66;
    public static final int INV_W = GameConfig.SCREEN_WIDTH - 192;
    public static final int INV_H = GameConfig.SCREEN_HEIGHT - 132;
    public static final EnumMap<EquipmentSlot, Rectangle> INV_DOLL_SLOTS = new EnumMap<>(EquipmentSlot.class);
    public static final Rectangle[] INV_BAG_SLOTS = new Rectangle[10];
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

        int cardW = 276;
        int cardH = 440;
        int gap = 24;
        int startX = (GameConfig.SCREEN_WIDTH - (cardW * 4 + gap * 3)) / 2;
        for (int i = 0; i < 4; i++) {
            CLASS_CARDS[i] = new Rectangle(startX + i * (cardW + gap), 185, cardW, cardH);
        }

        for (int i = 0; i < SPELL_BAR_SLOTS.length; i++) {
            SPELL_BAR_SLOTS[i] = new Rectangle(
                    HOTBAR_X + 7 + i * (SPELL_SLOT_W + SPELL_SLOT_GAP),
                    HOTBAR_Y + 7,
                    SPELL_SLOT_W,
                    SPELL_SLOT_H
            );
        }

        // Right Sidebar — 3x4 Equipment Doll (58x58 slots, 8px gap)
        int sDollX = SIDEBAR_X + 27;
        int sDollY = 32;
        int sSlot = 58;
        int sGap = 8;
        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.NECKLACE,   new Rectangle(sDollX,                  sDollY,                  sSlot, sSlot));
        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.HEAD,       new Rectangle(sDollX + (sSlot + sGap), sDollY,                  sSlot, sSlot));
        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.BACK,       new Rectangle(sDollX + 2 * (sSlot + sGap), sDollY,              sSlot, sSlot));

        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.LEFT_HAND,  new Rectangle(sDollX,                  sDollY + (sSlot + sGap), sSlot, sSlot));
        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.BODY,       new Rectangle(sDollX + (sSlot + sGap), sDollY + (sSlot + sGap), sSlot, sSlot));
        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.RIGHT_HAND, new Rectangle(sDollX + 2 * (sSlot + sGap), sDollY + (sSlot + sGap), sSlot, sSlot));

        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.RING,       new Rectangle(sDollX,                  sDollY + 2 * (sSlot + sGap), sSlot, sSlot));
        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.LEGS,       new Rectangle(sDollX + (sSlot + sGap), sDollY + 2 * (sSlot + sGap), sSlot, sSlot));
        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.AMMO,       new Rectangle(sDollX + 2 * (sSlot + sGap), sDollY + 2 * (sSlot + sGap), sSlot, sSlot));

        SIDEBAR_DOLL_SLOTS.put(EquipmentSlot.FEET,       new Rectangle(sDollX + (sSlot + sGap), sDollY + 3 * (sSlot + sGap), sSlot, sSlot));

        // Right Sidebar — 4x3 Backpack Container slots (48x48, 6px gap)
        int bStartX = BAG_PANEL_X + 8;
        int bStartY = BAG_PANEL_Y + 36;
        int bCell = 48;
        int bGap = 6;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 4; c++) {
                SIDEBAR_BAG_SLOTS[r * 4 + c] = new Rectangle(bStartX + c * (bCell + bGap), bStartY + r * (bCell + bGap), bCell, bCell);
            }
        }

        for (int i = 0; i < BATTLE_LIST_ROWS.length; i++) {
            BATTLE_LIST_ROWS[i] = new Rectangle(BATTLE_LIST_X + 8, BATTLE_LIST_Y + 32 + i * 38, BATTLE_LIST_W - 16, 34);
        }

        // Iconic 3x4 Equipment Doll Grid in center column
        int dollX = INV_X + 270;
        int dollY = INV_Y + 114;
        int slotSize = 78;
        int slotGap = 14;
        INV_DOLL_SLOTS.put(EquipmentSlot.NECKLACE,   new Rectangle(dollX,                            dollY,                            slotSize, slotSize));
        INV_DOLL_SLOTS.put(EquipmentSlot.HEAD,       new Rectangle(dollX + (slotSize + slotGap),     dollY,                            slotSize, slotSize));
        INV_DOLL_SLOTS.put(EquipmentSlot.BACK,       new Rectangle(dollX + 2 * (slotSize + slotGap), dollY,                            slotSize, slotSize));

        INV_DOLL_SLOTS.put(EquipmentSlot.LEFT_HAND,  new Rectangle(dollX,                            dollY + (slotSize + slotGap),     slotSize, slotSize));
        INV_DOLL_SLOTS.put(EquipmentSlot.BODY,       new Rectangle(dollX + (slotSize + slotGap),     dollY + (slotSize + slotGap),     slotSize, slotSize));
        INV_DOLL_SLOTS.put(EquipmentSlot.RIGHT_HAND, new Rectangle(dollX + 2 * (slotSize + slotGap), dollY + (slotSize + slotGap),     slotSize, slotSize));

        INV_DOLL_SLOTS.put(EquipmentSlot.RING,       new Rectangle(dollX,                            dollY + 2 * (slotSize + slotGap), slotSize, slotSize));
        INV_DOLL_SLOTS.put(EquipmentSlot.LEGS,       new Rectangle(dollX + (slotSize + slotGap),     dollY + 2 * (slotSize + slotGap), slotSize, slotSize));
        INV_DOLL_SLOTS.put(EquipmentSlot.AMMO,       new Rectangle(dollX + 2 * (slotSize + slotGap), dollY + 2 * (slotSize + slotGap), slotSize, slotSize));

        INV_DOLL_SLOTS.put(EquipmentSlot.FEET,       new Rectangle(dollX + (slotSize + slotGap),     dollY + 3 * (slotSize + slotGap), slotSize, slotSize));

        int bagX = dollX + 3 * (slotSize + slotGap) + 28;
        int bagW = INV_X + INV_W - bagX - 28;
        int bagTop = INV_Y + 114;
        for (int i = 0; i < INV_BAG_SLOTS.length; i++) {
            INV_BAG_SLOTS[i] = new Rectangle(bagX, bagTop + i * 50, bagW, 44);
        }
    }

    private UiLayout() {
    }
}
