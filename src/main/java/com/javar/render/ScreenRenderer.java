package com.javar.render;

import com.javar.appearance.Direction;
import com.javar.appearance.OutfitColors;
import com.javar.appearance.PaperdollCompositor;
import com.javar.appearance.PaperdollSpec;
import com.javar.appearance.TibiaColorPalette;
import com.javar.components.Appearance;
import com.javar.components.CharacterClass;
import com.javar.components.Equipment;
import com.javar.components.Inventory;
import com.javar.components.Stats;
import com.javar.ecs.World;
import com.javar.engine.AssetManager;
import com.javar.engine.GameConfig;
import com.javar.engine.SessionState;
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemInstance;
import com.javar.systems.EntitySpawners;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Renders all full-screen and modal UI views: Title, Tibia-style Character Creator,
 * Class Selection, Inventory & Paperdoll Equipment, Dialogue, Pause, and Game Over.
 */
public final class ScreenRenderer {

    private static final Font SUB_FONT = new Font("SansSerif", Font.BOLD, 18);
    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 15);
    private static final Font SMALL_FONT = new Font("SansSerif", Font.BOLD, 13);

    public void drawTitleScreen(Graphics2D g, AssetManager assets, SessionState session) {
        BufferedImage bg = assets.getRawImage("title/titleScreen.png");
        if (bg != null) {
            g.drawImage(bg, 0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT, null);
        } else {
            g.setColor(new Color(14, 18, 28));
            g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        }

        // Subtle dark gradient scrim for readability
        g.setColor(new Color(8, 10, 18, 155));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        int cx = GameConfig.SCREEN_WIDTH / 2;
        UiStyle.drawCenteredShadowText(g, "JavaR", cx, 210, assets.titleFont().deriveFont(Font.BOLD, 88f), UiStyle.ACCENT_GOLD);
        UiStyle.drawCenteredShadowText(g, "ECS RPG Engine  •  Tibia-Style Masked Paperdoll System", cx, 260, SUB_FONT, UiStyle.TEXT_PRIMARY);

        String[] options = {"NEW ADVENTURE (Character Creator)", "QUICK START (Default Hero)", "EXIT GAME"};
        int panelW = 460;
        int panelH = 220;
        UiStyle.drawPanel(g, cx - panelW / 2, 340, panelW, panelH, UiStyle.BORDER_GOLD);

        for (int i = 0; i < options.length; i++) {
            boolean selected = session.titleCursor == i;
            String label = (selected ? "▶  " : "    ") + options[i];
            Color col = selected ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY;
            UiStyle.drawCenteredShadowText(g, label, cx, 405 + i * 56, assets.uiBoldFont(), col);
        }

        UiStyle.drawCenteredShadowText(g, "Use [W/S] or [↑/↓] to navigate, [Enter] to select", cx, GameConfig.SCREEN_HEIGHT - 44, BODY_FONT, UiStyle.TEXT_MUTED);
    }

    public void drawCharacterCreator(
            Graphics2D g,
            AssetManager assets,
            SessionState session,
            Appearance draftAppearance,
            Direction previewDir,
            int previewWalkRow
    ) {
        g.setColor(new Color(12, 15, 24));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        int cx = GameConfig.SCREEN_WIDTH / 2;
        UiStyle.drawCenteredShadowText(g, "CHARACTER CREATOR", cx, 62, assets.titleFont().deriveFont(Font.BOLD, 42f), UiStyle.ACCENT_GOLD);
        UiStyle.drawCenteredShadowText(g, "Customize Body Parts & Tibia 133-Color Outfit Mask Channels", cx, 94, BODY_FONT, UiStyle.TEXT_MUTED);

        // Left panel: Parts + Tibia color channels
        int lx = 48;
        int ly = 118;
        int lw = 680;
        int lh = 690;
        UiStyle.drawPanel(g, lx, ly, lw, lh, UiStyle.BORDER_GOLD);

        OutfitColors colors = draftAppearance.colors;
        String[] rows = {
                "Body Style: " + (draftAppearance.bodyIndex + 1) + " / " + Math.max(1, assets.bodyParts().size()),
                "Hair Style: " + (draftAppearance.hairIndex == 0 ? "None" : "#" + draftAppearance.hairIndex),
                "Cloth Style: " + (draftAppearance.clothIndex == 0 ? "None" : "#" + draftAppearance.clothIndex),
                "Legs Style: " + (draftAppearance.legsIndex == 0 ? "None" : "#" + draftAppearance.legsIndex),
                "Skin Tint (Body Mask): " + colorLabel(colors.skinIndex()),
                "Hair Color (Yellow Mask): " + colorLabel(colors.headIndex()),
                "Primary Color (Red Mask): " + colorLabel(colors.primaryIndex()),
                "Secondary Color (Green Mask): " + colorLabel(colors.secondaryIndex()),
                "Detail Accent (Blue Mask): " + colorLabel(colors.detailIndex()),
                "▶  CONTINUE TO CLASS SELECTION",
                "←  BACK TO TITLE"
        };

        int rowY = ly + 42;
        for (int i = 0; i < rows.length; i++) {
            boolean selected = session.creatorRow == i;
            if (selected) {
                g.setColor(new Color(245, 205, 95, 38));
                g.fillRoundRect(lx + 16, rowY - 22, lw - 32, 32, 8, 8);
            }
            g.setFont(SUB_FONT);
            Color textCol = selected ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY;
            String prefix = (i < 9 && selected) ? "◀  " : (selected ? "▶  " : "    ");
            String suffix = (i < 9 && selected) ? "  ▶" : "";
            UiStyle.drawShadowText(g, prefix + rows[i] + suffix, lx + 28, rowY, textCol);

            // Show color swatch next to color rows (4..8)
            if (i >= 4 && i <= 8) {
                int idx = switch (i) {
                    case 4 -> colors.skinIndex();
                    case 5 -> colors.headIndex();
                    case 6 -> colors.primaryIndex();
                    case 7 -> colors.secondaryIndex();
                    default -> colors.detailIndex();
                };
                Color swatch = TibiaColorPalette.get(idx);
                int swX = lx + lw - 74;
                int swY = rowY - 17;
                if (swatch != null) {
                    g.setColor(swatch);
                    g.fillRoundRect(swX, swY, 42, 22, 6, 6);
                } else {
                    g.setColor(UiStyle.PANEL_BG_LIGHT);
                    g.fillRoundRect(swX, swY, 42, 22, 6, 6);
                }
                g.setColor(Color.WHITE);
                g.drawRoundRect(swX, swY, 42, 22, 6, 6);
            }
            rowY += 38;
        }

        // Tibia 133-color palette grid at bottom of left panel
        int palX = lx + 28;
        int palY = ly + 474;
        g.setFont(SMALL_FONT);
        UiStyle.drawShadowText(g, "Tibia 133-Color Palette  ([A/D] step ±1, [Shift+A/D] step ±19 row, [X] reset original)", palX, palY - 10, UiStyle.TEXT_MUTED);

        int activePaletteIdx = switch (session.creatorRow) {
            case 4 -> colors.skinIndex();
            case 5 -> colors.headIndex();
            case 6 -> colors.primaryIndex();
            case 7 -> colors.secondaryIndex();
            case 8 -> colors.detailIndex();
            default -> -2;
        };

        int cellW = 32;
        int cellH = 26;
        for (int r = 0; r < TibiaColorPalette.ROWS; r++) {
            for (int c = 0; c < TibiaColorPalette.COLS; c++) {
                int idx = r * TibiaColorPalette.COLS + c;
                int cxCell = palX + c * cellW;
                int cyCell = palY + r * cellH;
                g.setColor(TibiaColorPalette.get(idx));
                g.fillRect(cxCell, cyCell, cellW - 2, cellH - 2);
                if (idx == activePaletteIdx) {
                    g.setColor(Color.WHITE);
                    g.setStroke(new BasicStroke(2.5f));
                    g.drawRect(cxCell - 1, cyCell - 1, cellW, cellH);
                    g.setStroke(new BasicStroke(1f));
                }
            }
        }

        // Right panel: Large live animated paperdoll preview
        int rx = 752;
        int ry = 118;
        int rw = 480;
        int rh = 690;
        UiStyle.drawPanel(g, rx, ry, rw, rh, UiStyle.BORDER_GOLD);

        int previewCenterX = rx + rw / 2;
        UiStyle.drawCenteredShadowText(g, "LIVE PAPERDOLL PREVIEW", previewCenterX, ry + 42, SUB_FONT, UiStyle.ACCENT_GOLD);

        // Pedestal
        g.setColor(new Color(40, 48, 70, 180));
        g.fillOval(previewCenterX - 110, ry + 365, 220, 48);

        PaperdollSpec previewSpec = EntitySpawners.buildPaperdollSpec(draftAppearance, null, assets, 7);
        BufferedImage sheet = assets.paperdollCompositor().compose(previewSpec);
        BufferedImage frame = PaperdollCompositor.extractFrame(sheet, previewDir, previewWalkRow);
        g.drawImage(frame, previewCenterX - frame.getWidth() / 2, ry + 155, null);

        UiStyle.drawCenteredShadowText(g, "Facing: " + previewDir.name(), previewCenterX, ry + 455, SUB_FONT, UiStyle.TEXT_PRIMARY);
        UiStyle.drawCenteredShadowText(g, "[Q / E] Rotate Preview", previewCenterX, ry + 510, BODY_FONT, UiStyle.TEXT_MUTED);
        UiStyle.drawCenteredShadowText(g, "[Space] Toggle Walk Animation", previewCenterX, ry + 538, BODY_FONT, UiStyle.TEXT_MUTED);
        UiStyle.drawCenteredShadowText(g, "[R] Randomize Style & Colors", previewCenterX, ry + 566, BODY_FONT, UiStyle.ACCENT_GOLD);
        UiStyle.drawCenteredShadowText(g, "[Enter] Confirm Selection", previewCenterX, ry + 610, SUB_FONT, UiStyle.HP_GREEN);
    }

    public void drawClassSelection(Graphics2D g, AssetManager assets, SessionState session) {
        g.setColor(new Color(12, 15, 24));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        int cx = GameConfig.SCREEN_WIDTH / 2;
        UiStyle.drawCenteredShadowText(g, "CHOOSE YOUR CLASS", cx, 92, assets.titleFont().deriveFont(Font.BOLD, 46f), UiStyle.ACCENT_GOLD);
        UiStyle.drawCenteredShadowText(g, "Each class starts with unique stats, active skill, and visible paperdoll equipment", cx, 132, BODY_FONT, UiStyle.TEXT_MUTED);

        CharacterClass[] classes = CharacterClass.values();
        int cardW = 350;
        int cardH = 440;
        int gap = 36;
        int startX = (GameConfig.SCREEN_WIDTH - (cardW * 3 + gap * 2)) / 2;
        int cardY = 185;

        for (int i = 0; i < classes.length; i++) {
            CharacterClass cls = classes[i];
            boolean selected = session.classCursor == i;
            int x = startX + i * (cardW + gap);
            UiStyle.drawPanel(g, x, cardY, cardW, cardH, selected ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_MUTED);

            int cardCx = x + cardW / 2;
            UiStyle.drawCenteredShadowText(g, cls.displayName.toUpperCase(), cardCx, cardY + 52, assets.uiBoldFont(), selected ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY);

            g.setFont(BODY_FONT);
            int sy = cardY + 110;
            UiStyle.drawShadowText(g, "Base HP:      " + cls.baseHp, x + 36, sy, UiStyle.HP_GREEN);
            UiStyle.drawShadowText(g, "Base Mana:    " + cls.baseMana, x + 36, sy + 32, UiStyle.MP_BLUE);
            UiStyle.drawShadowText(g, "Attack:       " + cls.baseAttack, x + 36, sy + 64, UiStyle.TEXT_PRIMARY);
            UiStyle.drawShadowText(g, "Defense:      " + cls.baseDefense, x + 36, sy + 96, UiStyle.TEXT_PRIMARY);
            UiStyle.drawShadowText(g, "Move Speed:   " + (int) cls.baseSpeed, x + 36, sy + 128, UiStyle.TEXT_PRIMARY);

            UiStyle.drawShadowText(g, "Signature Skill [Q]:", x + 36, sy + 184, UiStyle.ACCENT_GOLD);
            UiStyle.drawShadowText(g, cls.skillName + " (" + cls.skillManaCost + " MP)", x + 36, sy + 210, UiStyle.TEXT_PRIMARY);

            if (selected) {
                UiStyle.drawCenteredShadowText(g, "▶  PRESS [ENTER] TO BEGIN", cardCx, cardY + cardH - 36, SMALL_FONT, UiStyle.ACCENT_GOLD);
            }
        }

        UiStyle.drawCenteredShadowText(g, "[A / D] Switch Class   •   [Enter] Start Adventure   •   [Esc] Back to Creator", cx, GameConfig.SCREEN_HEIGHT - 56, BODY_FONT, UiStyle.TEXT_MUTED);
    }

    public void drawInventoryScreen(Graphics2D g, World world, AssetManager assets, SessionState session) {
        g.setColor(new Color(0, 0, 0, 165));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        int playerId = session.playerEntityId;
        if (!world.isAlive(playerId)) {
            return;
        }
        Stats stats = world.require(playerId, Stats.class);
        Equipment equip = world.require(playerId, Equipment.class);
        Inventory inv = world.require(playerId, Inventory.class);
        Appearance app = world.require(playerId, Appearance.class);

        int px = 110;
        int py = 80;
        int pw = GameConfig.SCREEN_WIDTH - 220;
        int ph = GameConfig.SCREEN_HEIGHT - 160;
        UiStyle.drawPanel(g, px, py, pw, ph, UiStyle.BORDER_GOLD);

        UiStyle.drawCenteredShadowText(g, "EQUIPMENT & INVENTORY", GameConfig.SCREEN_WIDTH / 2, py + 44, assets.uiBoldFont(), UiStyle.ACCENT_GOLD);

        // Left: Live paperdoll + equipped slots
        int leftX = px + 28;
        int topY = py + 72;
        g.setColor(UiStyle.PANEL_BG_LIGHT);
        g.fillRoundRect(leftX, topY, 210, 210, 12, 12);
        BufferedImage sheet = EntitySpawners.resolveAppearanceSheet(app, equip, assets);
        BufferedImage idle = PaperdollCompositor.extractFrame(sheet, Direction.DOWN, 0);
        g.drawImage(idle, leftX + 25, topY + 25, 160, 160, null);

        // Stats box below preview
        g.setFont(BODY_FONT);
        int statY = topY + 240;
        UiStyle.drawShadowText(g, "Level " + stats.level + "   Gold: " + inv.gold + "g", leftX, statY, UiStyle.ACCENT_GOLD);
        UiStyle.drawShadowText(g, "HP:  " + stats.health + " / " + stats.effectiveMaxHealth(), leftX, statY + 28, UiStyle.HP_GREEN);
        UiStyle.drawShadowText(g, "MP:  " + stats.mana + " / " + stats.effectiveMaxMana(), leftX, statY + 54, UiStyle.MP_BLUE);
        UiStyle.drawShadowText(g, "ATK: " + stats.effectiveAttack() + " (+" + stats.equipAttack + ")", leftX, statY + 80, UiStyle.TEXT_PRIMARY);
        UiStyle.drawShadowText(g, "DEF: " + stats.effectiveDefense() + " (+" + stats.equipDefense + ")", leftX, statY + 106, UiStyle.TEXT_PRIMARY);

        // Middle: Equipment Slots
        int eqX = leftX + 235;
        g.setFont(SUB_FONT);
        UiStyle.drawShadowText(g, "Equipped Gear", eqX, topY + 20, session.inventoryInEquipmentPane ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY);
        EquipmentSlot[] visibleSlots = {
                EquipmentSlot.BODY, EquipmentSlot.RIGHT_HAND, EquipmentSlot.LEFT_HAND,
                EquipmentSlot.FEET, EquipmentSlot.HEAD, EquipmentSlot.LEGS
        };
        g.setFont(BODY_FONT);
        for (int i = 0; i < visibleSlots.length; i++) {
            EquipmentSlot slot = visibleSlots[i];
            ItemInstance item = equip.get(slot);
            int ry = topY + 42 + i * 52;
            boolean selected = session.inventoryInEquipmentPane && session.equipmentSlotCursor == i;
            g.setColor(selected ? new Color(245, 205, 95, 50) : UiStyle.PANEL_BG_LIGHT);
            g.fillRoundRect(eqX, ry, 280, 44, 8, 8);
            g.setColor(selected ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_MUTED);
            g.drawRoundRect(eqX, ry, 280, 44, 8, 8);
            String text = slot.displayName() + ": " + (item != null ? item.definition().name() : "— Empty —");
            UiStyle.drawShadowText(g, text, eqX + 12, ry + 27, item != null ? UiStyle.TEXT_PRIMARY : UiStyle.TEXT_MUTED);
        }

        // Right: Backpack list
        int bagX = eqX + 310;
        int bagW = px + pw - bagX - 28;
        g.setFont(SUB_FONT);
        UiStyle.drawShadowText(g, "Backpack (" + inv.items.size() + "/" + inv.capacity + ")", bagX, topY + 20, !session.inventoryInEquipmentPane ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY);

        g.setFont(BODY_FONT);
        int maxRows = Math.min(inv.items.size(), 9);
        for (int i = 0; i < maxRows; i++) {
            ItemInstance item = inv.items.get(i);
            int ry = topY + 42 + i * 48;
            boolean selected = !session.inventoryInEquipmentPane && session.inventoryCursor == i;
            g.setColor(selected ? new Color(245, 205, 95, 50) : UiStyle.PANEL_BG_LIGHT);
            g.fillRoundRect(bagX, ry, bagW, 42, 8, 8);
            g.setColor(selected ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_MUTED);
            g.drawRoundRect(bagX, ry, bagW, 42, 8, 8);

            BufferedImage icon = assets.getRawImage(item.definition().iconPath());
            if (icon != null) {
                g.drawImage(icon, bagX + 8, ry + 5, 32, 32, null);
            }
            String qty = item.quantity() > 1 ? " x" + item.quantity() : "";
            UiStyle.drawShadowText(g, item.definition().name() + qty, bagX + 48, ry + 26, UiStyle.TEXT_PRIMARY);
        }

        // Footer controls
        UiStyle.drawCenteredShadowText(
                g,
                "[W/S] Select   •   [A/D] Switch Pane   •   [Enter] Equip / Unequip / Use   •   [C] Dye Equipped   •   [I / Esc] Close",
                GameConfig.SCREEN_WIDTH / 2,
                py + ph - 26,
                SMALL_FONT,
                UiStyle.TEXT_MUTED
        );
    }

    public void drawDialogue(Graphics2D g, AssetManager assets, SessionState session) {
        int w = GameConfig.SCREEN_WIDTH - 240;
        int h = 190;
        int x = 120;
        int y = 44;
        UiStyle.drawPanel(g, x, y, w, h, UiStyle.BORDER_GOLD);

        g.setFont(assets.uiBoldFont());
        UiStyle.drawShadowText(g, session.dialogueSpeaker, x + 28, y + 40, UiStyle.ACCENT_GOLD);

        g.setFont(SUB_FONT);
        int ly = y + 82;
        for (String line : session.dialogueText.split("\n")) {
            UiStyle.drawShadowText(g, line, x + 28, ly, UiStyle.TEXT_PRIMARY);
            ly += 30;
        }

        g.setFont(SMALL_FONT);
        UiStyle.drawShadowText(g, "Press [Enter] or [E] to continue...", x + w - 250, y + h - 22, UiStyle.TEXT_MUTED);
    }

    public void drawPauseOverlay(Graphics2D g, AssetManager assets) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        int cx = GameConfig.SCREEN_WIDTH / 2;
        UiStyle.drawCenteredShadowText(g, "PAUSED", cx, GameConfig.SCREEN_HEIGHT / 2 - 20, assets.titleFont(), UiStyle.ACCENT_GOLD);
        UiStyle.drawCenteredShadowText(g, "Press [P] or [Esc] to Resume   •   [Backspace] Return to Title", cx, GameConfig.SCREEN_HEIGHT / 2 + 34, SUB_FONT, UiStyle.TEXT_PRIMARY);
    }

    public void drawGameOverOverlay(Graphics2D g, AssetManager assets) {
        g.setColor(new Color(25, 0, 0, 175));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        int cx = GameConfig.SCREEN_WIDTH / 2;
        UiStyle.drawCenteredShadowText(g, "YOU HAVE FALLEN", cx, GameConfig.SCREEN_HEIGHT / 2 - 20, assets.titleFont(), UiStyle.HP_RED);
        UiStyle.drawCenteredShadowText(g, "Press [Enter] to Respawn   •   [Esc] Return to Title", cx, GameConfig.SCREEN_HEIGHT / 2 + 40, SUB_FONT, UiStyle.TEXT_PRIMARY);
    }

    private static String colorLabel(int index) {
        return index == TibiaColorPalette.ORIGINAL ? "Original" : "Palette #" + index;
    }
}
