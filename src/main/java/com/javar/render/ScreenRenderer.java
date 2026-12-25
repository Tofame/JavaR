package com.javar.render;

import com.javar.appearance.Direction;
import com.javar.appearance.OutfitColors;
import com.javar.appearance.PaperdollCompositor;
import com.javar.appearance.PaperdollSpec;
import com.javar.appearance.OutfitColorPalette;
import com.javar.components.Appearance;
import com.javar.components.CharacterClass;
import com.javar.components.Equipment;
import com.javar.components.Inventory;
import com.javar.components.Stats;
import com.javar.ecs.World;
import com.javar.engine.AssetManager;
import com.javar.engine.GameConfig;
import com.javar.engine.GameSettings;
import com.javar.engine.InputState;
import com.javar.engine.SessionState;
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemInstance;
import com.javar.systems.EntitySpawners;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Renders all full-screen and modal UI views with full mouse hover highlights and clickable controls.
 */
public final class ScreenRenderer {

    private static final Font SUB_FONT = new Font("SansSerif", Font.BOLD, 17);
    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 15);
    private static final Font SMALL_FONT = new Font("SansSerif", Font.BOLD, 13);

    public void drawTitleScreen(Graphics2D g, AssetManager assets, SessionState session, InputState input) {
        BufferedImage bg = assets.getRawImage("title/titleScreen.png");
        if (bg != null) {
            g.drawImage(bg, 0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT, null);
        } else {
            g.setColor(new Color(14, 18, 28));
            g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        }

        g.setColor(new Color(8, 10, 18, 155));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        int cx = GameConfig.SCREEN_WIDTH / 2;
        UiStyle.drawCenteredShadowText(g, "JavaR", cx, 210, assets.titleFont().deriveFont(Font.BOLD, 88f), UiStyle.ACCENT_GOLD);
        UiStyle.drawCenteredShadowText(g, "ECS RPG Engine  •  Color-Masked Paperdoll System", cx, 260, SUB_FONT, UiStyle.TEXT_PRIMARY);

        String[] options = {"NEW ADVENTURE (Character Creator)", "QUICK START (Default Hero)", "OPTIONS & VIDEO SETTINGS", "EXIT GAME"};
        UiStyle.drawPanel(g, cx - 230, 330, 460, 272, UiStyle.BORDER_GOLD);

        int mx = input.mouseX();
        int my = input.mouseY();
        for (int i = 0; i < options.length; i++) {
            Rectangle btn = UiLayout.TITLE_BUTTONS[i];
            boolean active = session.titleCursor == i || btn.contains(mx, my);
            drawButton(g, btn, options[i], active, SUB_FONT);
        }

        UiStyle.drawCenteredShadowText(g, "Click any option with Mouse or use [W/S] + [Enter]", cx, GameConfig.SCREEN_HEIGHT - 44, BODY_FONT, UiStyle.TEXT_MUTED);
    }

    public void drawCharacterCreator(
            Graphics2D g,
            AssetManager assets,
            SessionState session,
            InputState input,
            Appearance draftAppearance,
            Direction previewDir,
            int previewWalkRow,
            boolean previewWalking
    ) {
        g.setColor(new Color(12, 15, 24));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        int cx = GameConfig.SCREEN_WIDTH / 2;
        int mx = input.mouseX();
        int my = input.mouseY();
        UiStyle.drawCenteredShadowText(g, "CHARACTER CREATOR", cx, 58, assets.titleFont().deriveFont(Font.BOLD, 42f), UiStyle.ACCENT_GOLD);
        UiStyle.drawCenteredShadowText(g, "Click rows to cycle parts • Click any of the 133 palette swatches to paint the selected channel", cx, 90, BODY_FONT, UiStyle.TEXT_MUTED);

        // Left panel
        int lx = 48;
        int ly = 114;
        int lw = 680;
        int lh = 706;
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
                "Detail Accent (Blue Mask): " + colorLabel(colors.detailIndex())
        };

        for (int i = 0; i < rows.length; i++) {
            Rectangle rect = UiLayout.CREATOR_ROWS[i];
            boolean selected = session.creatorRow == i;
            boolean hovered = rect.contains(mx, my);
            if (selected || hovered) {
                g.setColor(selected ? new Color(245, 205, 95, 48) : new Color(255, 255, 255, 18));
                g.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);
            }
            if (selected) {
                g.setColor(UiStyle.ACCENT_GOLD);
                g.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);
            }

            g.setFont(SUB_FONT);
            Color textCol = selected ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY;
            String label = (i < 4 ? "◀   " : (selected ? "●   " : "    ")) + rows[i] + (i < 4 ? "   ▶" : "");
            UiStyle.drawShadowText(g, label, rect.x + 14, rect.y + 22, textCol);

            if (i >= 4) {
                int idx = switch (i) {
                    case 4 -> colors.skinIndex();
                    case 5 -> colors.headIndex();
                    case 6 -> colors.primaryIndex();
                    case 7 -> colors.secondaryIndex();
                    default -> colors.detailIndex();
                };
                Color swatch = OutfitColorPalette.get(idx);
                int swX = rect.x + rect.width - 58;
                int swY = rect.y + 5;
                g.setColor(swatch != null ? swatch : UiStyle.PANEL_BG_LIGHT);
                g.fillRoundRect(swX, swY, 44, 22, 6, 6);
                g.setColor(Color.WHITE);
                g.drawRoundRect(swX, swY, 44, 22, 6, 6);
            }
        }

        // 133-color clickable palette grid
        g.setFont(SMALL_FONT);
        UiStyle.drawShadowText(g, "133-Color Outfit Palette — Click any swatch to paint active channel:", 76, 496, UiStyle.ACCENT_GOLD);

        int activePaletteIdx = switch (session.creatorRow) {
            case 4 -> colors.skinIndex();
            case 5 -> colors.headIndex();
            case 6 -> colors.primaryIndex();
            case 7 -> colors.secondaryIndex();
            case 8 -> colors.detailIndex();
            default -> -2;
        };

        for (int idx = 0; idx < OutfitColorPalette.SIZE; idx++) {
            Rectangle cell = UiLayout.CREATOR_PALETTE_CELLS[idx];
            g.setColor(OutfitColorPalette.get(idx));
            g.fillRect(cell.x, cell.y, cell.width, cell.height);
            if (idx == activePaletteIdx || cell.contains(mx, my)) {
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(2.2f));
                g.drawRect(cell.x - 1, cell.y - 1, cell.width + 2, cell.height + 2);
                g.setStroke(new BasicStroke(1f));
            }
        }

        // Right panel: Large live animated paperdoll preview + clickable buttons
        int rx = 752;
        int ry = 114;
        int rw = 480;
        int rh = 706;
        UiStyle.drawPanel(g, rx, ry, rw, rh, UiStyle.BORDER_GOLD);

        int previewCenterX = rx + rw / 2;
        UiStyle.drawCenteredShadowText(g, "LIVE PAPERDOLL PREVIEW", previewCenterX, ry + 42, SUB_FONT, UiStyle.ACCENT_GOLD);

        g.setColor(new Color(40, 48, 70, 180));
        g.fillOval(previewCenterX - 110, ry + 355, 220, 48);

        PaperdollSpec previewSpec = EntitySpawners.buildPaperdollSpec(draftAppearance, null, assets, 7);
        BufferedImage sheet = assets.paperdollCompositor().compose(previewSpec);
        BufferedImage frame = PaperdollCompositor.extractFrame(sheet, previewDir, previewWalkRow);
        g.drawImage(frame, previewCenterX - frame.getWidth() / 2, ry + 145, null);

        UiStyle.drawCenteredShadowText(g, "Facing: " + previewDir.name(), previewCenterX, ry + 426, SUB_FONT, UiStyle.TEXT_PRIMARY);

        drawButton(g, UiLayout.CREATOR_BTN_ROT_LEFT, "◀ Rotate", UiLayout.CREATOR_BTN_ROT_LEFT.contains(mx, my), SMALL_FONT);
        drawButton(g, UiLayout.CREATOR_BTN_WALK, previewWalking ? "Walk: ON" : "Walk: OFF", UiLayout.CREATOR_BTN_WALK.contains(mx, my), SMALL_FONT);
        drawButton(g, UiLayout.CREATOR_BTN_ROT_RIGHT, "Rotate ▶", UiLayout.CREATOR_BTN_ROT_RIGHT.contains(mx, my), SMALL_FONT);
        drawButton(g, UiLayout.CREATOR_BTN_RANDOM, "Randomize [R]", UiLayout.CREATOR_BTN_RANDOM.contains(mx, my), SMALL_FONT);
        drawButton(g, UiLayout.CREATOR_BTN_RESET_COLOR, "Reset Color [X]", UiLayout.CREATOR_BTN_RESET_COLOR.contains(mx, my), SMALL_FONT);
        drawButton(g, UiLayout.CREATOR_BTN_CONTINUE, "Continue ▶", UiLayout.CREATOR_BTN_CONTINUE.contains(mx, my), SUB_FONT);
        drawButton(g, UiLayout.CREATOR_BTN_BACK, "← Back", UiLayout.CREATOR_BTN_BACK.contains(mx, my), SUB_FONT);
    }

    public void drawClassSelection(Graphics2D g, AssetManager assets, SessionState session, InputState input) {
        g.setColor(new Color(12, 15, 24));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        int cx = GameConfig.SCREEN_WIDTH / 2;
        int mx = input.mouseX();
        int my = input.mouseY();
        UiStyle.drawCenteredShadowText(g, "CHOOSE YOUR CLASS", cx, 92, assets.titleFont().deriveFont(Font.BOLD, 46f), UiStyle.ACCENT_GOLD);
        UiStyle.drawCenteredShadowText(g, "Click a class card to begin your adventure with class stats, skills, and starting gear", cx, 132, BODY_FONT, UiStyle.TEXT_MUTED);

        CharacterClass[] classes = CharacterClass.values();
        for (int i = 0; i < classes.length; i++) {
            CharacterClass cls = classes[i];
            Rectangle card = UiLayout.CLASS_CARDS[i];
            boolean selected = session.classCursor == i || card.contains(mx, my);
            UiStyle.drawPanel(g, card.x, card.y, card.width, card.height, selected ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_MUTED);

            int cardCx = card.x + card.width / 2;
            UiStyle.drawCenteredShadowText(g, cls.displayName.toUpperCase(), cardCx, card.y + 52, assets.uiBoldFont(), selected ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY);

            g.setFont(BODY_FONT);
            int sy = card.y + 110;
            UiStyle.drawShadowText(g, "Base HP:      " + cls.baseHp, card.x + 36, sy, UiStyle.HP_GREEN);
            UiStyle.drawShadowText(g, "Base Mana:    " + cls.baseMana, card.x + 36, sy + 32, UiStyle.MP_BLUE);
            UiStyle.drawShadowText(g, "Attack:       " + cls.baseAttack, card.x + 36, sy + 64, UiStyle.TEXT_PRIMARY);
            UiStyle.drawShadowText(g, "Defense:      " + cls.baseDefense, card.x + 36, sy + 96, UiStyle.TEXT_PRIMARY);
            UiStyle.drawShadowText(g, "Move Speed:   " + (int) cls.baseSpeed, card.x + 36, sy + 128, UiStyle.TEXT_PRIMARY);

            UiStyle.drawShadowText(g, "Signature Skill [Q]:", card.x + 36, sy + 184, UiStyle.ACCENT_GOLD);
            UiStyle.drawShadowText(g, cls.skillName + " (" + cls.skillManaCost + " MP)", card.x + 36, sy + 210, UiStyle.TEXT_PRIMARY);

            if (selected) {
                UiStyle.drawCenteredShadowText(g, "▶  CLICK OR PRESS [ENTER]", cardCx, card.y + card.height - 36, SMALL_FONT, UiStyle.ACCENT_GOLD);
            }
        }

        drawButton(g, UiLayout.CLASS_BTN_BACK, "← Back to Creator", UiLayout.CLASS_BTN_BACK.contains(mx, my), SUB_FONT);
    }

    public void drawInventoryScreen(Graphics2D g, World world, AssetManager assets, SessionState session, InputState input) {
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

        int mx = input.mouseX();
        int my = input.mouseY();
        UiStyle.drawPanel(g, UiLayout.INV_X, UiLayout.INV_Y, UiLayout.INV_W, UiLayout.INV_H, UiStyle.BORDER_GOLD);

        UiStyle.drawCenteredShadowText(g, "EQUIPMENT & INVENTORY", GameConfig.SCREEN_WIDTH / 2, UiLayout.INV_Y + 44, assets.uiBoldFont(), UiStyle.ACCENT_GOLD);
        drawButton(g, UiLayout.INV_BTN_CLOSE, "Close [X]", UiLayout.INV_BTN_CLOSE.contains(mx, my), SMALL_FONT);

        // Left: Live paperdoll + stats
        int leftX = UiLayout.INV_X + 28;
        int topY = UiLayout.INV_Y + 72;
        g.setColor(UiStyle.PANEL_BG_LIGHT);
        g.fillRoundRect(leftX, topY, 210, 210, 12, 12);
        BufferedImage sheet = EntitySpawners.resolveAppearanceSheet(app, equip, assets);
        BufferedImage idle = PaperdollCompositor.extractFrame(sheet, Direction.DOWN, 0);
        g.drawImage(idle, leftX + 25, topY + 25, 160, 160, null);

        g.setFont(BODY_FONT);
        int statY = topY + 240;
        UiStyle.drawShadowText(g, "Level " + stats.level + "   Gold: " + inv.gold + "g", leftX, statY, UiStyle.ACCENT_GOLD);
        UiStyle.drawShadowText(g, "HP:  " + stats.health + " / " + stats.effectiveMaxHealth(), leftX, statY + 28, UiStyle.HP_GREEN);
        UiStyle.drawShadowText(g, "MP:  " + stats.mana + " / " + stats.effectiveMaxMana(), leftX, statY + 54, UiStyle.MP_BLUE);
        UiStyle.drawShadowText(g, "ATK: " + stats.effectiveAttack() + " (+" + stats.equipAttack + ")", leftX, statY + 80, UiStyle.TEXT_PRIMARY);
        UiStyle.drawShadowText(g, "DEF: " + stats.effectiveDefense() + " (+" + stats.equipDefense + ")", leftX, statY + 106, UiStyle.TEXT_PRIMARY);

        // Middle: Equipped Slots
        int eqX = UiLayout.INV_EQUIP_SLOTS[0].x;
        g.setFont(SUB_FONT);
        UiStyle.drawShadowText(g, "Equipped (L-Click Unequip, R-Click Dye)", eqX, topY + 20, UiStyle.ACCENT_GOLD);
        EquipmentSlot[] visibleSlots = {
                EquipmentSlot.BODY, EquipmentSlot.RIGHT_HAND, EquipmentSlot.LEFT_HAND,
                EquipmentSlot.FEET, EquipmentSlot.HEAD, EquipmentSlot.LEGS
        };
        g.setFont(BODY_FONT);
        for (int i = 0; i < visibleSlots.length; i++) {
            EquipmentSlot slot = visibleSlots[i];
            ItemInstance item = equip.get(slot);
            Rectangle rect = UiLayout.INV_EQUIP_SLOTS[i];
            boolean active = (session.inventoryInEquipmentPane && session.equipmentSlotCursor == i) || rect.contains(mx, my);
            g.setColor(active ? new Color(245, 205, 95, 50) : UiStyle.PANEL_BG_LIGHT);
            g.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);
            g.setColor(active ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_MUTED);
            g.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);
            String text = slot.displayName() + ": " + (item != null ? item.definition().name() : "— Empty —");
            UiStyle.drawShadowText(g, text, rect.x + 12, rect.y + 27, item != null ? UiStyle.TEXT_PRIMARY : UiStyle.TEXT_MUTED);
        }

        // Right: Backpack list
        int bagX = UiLayout.INV_BAG_SLOTS[0].x;
        g.setFont(SUB_FONT);
        UiStyle.drawShadowText(g, "Backpack (" + inv.items.size() + "/" + inv.capacity + ") — Click to Equip/Use", bagX, topY + 20, UiStyle.ACCENT_GOLD);

        g.setFont(BODY_FONT);
        int maxRows = Math.min(inv.items.size(), UiLayout.INV_BAG_SLOTS.length);
        for (int i = 0; i < maxRows; i++) {
            ItemInstance item = inv.items.get(i);
            Rectangle rect = UiLayout.INV_BAG_SLOTS[i];
            boolean active = (!session.inventoryInEquipmentPane && session.inventoryCursor == i) || rect.contains(mx, my);
            g.setColor(active ? new Color(245, 205, 95, 50) : UiStyle.PANEL_BG_LIGHT);
            g.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);
            g.setColor(active ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_MUTED);
            g.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);

            BufferedImage icon = assets.getRawImage(item.definition().iconPath());
            if (icon != null) {
                g.drawImage(icon, rect.x + 8, rect.y + 5, 32, 32, null);
            }
            String qty = item.quantity() > 1 ? " x" + item.quantity() : "";
            UiStyle.drawShadowText(g, item.definition().name() + qty, rect.x + 48, rect.y + 26, UiStyle.TEXT_PRIMARY);
        }

        UiStyle.drawCenteredShadowText(
                g,
                "Mouse: Left-Click Equip / Unequip / Use  •  Right-Click Equipped Slot to Dye  •  Keyboard: WASD + Enter + C",
                GameConfig.SCREEN_WIDTH / 2,
                UiLayout.INV_Y + UiLayout.INV_H - 26,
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
        UiStyle.drawShadowText(g, "Click anywhere or press [Enter] to continue...", x + w - 290, y + h - 22, UiStyle.TEXT_MUTED);
    }

    public void drawPauseOverlay(Graphics2D g, AssetManager assets, InputState input) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        int cx = GameConfig.SCREEN_WIDTH / 2;
        UiStyle.drawCenteredShadowText(g, "PAUSED", cx, GameConfig.SCREEN_HEIGHT / 2 - 20, assets.titleFont(), UiStyle.ACCENT_GOLD);

        int mx = input.mouseX();
        int my = input.mouseY();
        drawButton(g, UiLayout.PAUSE_BTN_RESUME, "Resume [P]", UiLayout.PAUSE_BTN_RESUME.contains(mx, my), SUB_FONT);
        drawButton(g, UiLayout.PAUSE_BTN_OPTIONS, "Options [O]", UiLayout.PAUSE_BTN_OPTIONS.contains(mx, my), SUB_FONT);
        drawButton(g, UiLayout.PAUSE_BTN_TITLE, "Return to Title", UiLayout.PAUSE_BTN_TITLE.contains(mx, my), SUB_FONT);
    }

    public void drawOptionsScreen(
            Graphics2D g,
            AssetManager assets,
            SessionState session,
            InputState input,
            GameSettings settings
    ) {
        g.setColor(new Color(10, 13, 22, 220));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        int cx = GameConfig.SCREEN_WIDTH / 2;
        int mx = input.mouseX();
        int my = input.mouseY();
        UiStyle.drawPanel(g, UiLayout.OPT_X, UiLayout.OPT_Y, UiLayout.OPT_W, UiLayout.OPT_H, UiStyle.BORDER_GOLD);

        UiStyle.drawCenteredShadowText(g, "OPTIONS & SETTINGS", cx, UiLayout.OPT_Y + 48, assets.titleFont().deriveFont(Font.BOLD, 36f), UiStyle.ACCENT_GOLD);
        UiStyle.drawCenteredShadowText(g, "Click left/right side of any setting to adjust  •  [F11] Quick Fullscreen Toggle", cx, UiLayout.OPT_Y + 76, SMALL_FONT, UiStyle.TEXT_MUTED);

        String[][] rows = {
                {"Resolution", settings.resolution().label()},
                {"Display Mode", settings.displayMode.label},
                {"VSync / FPS Cap", settings.frameLimit.label},
                {"Master Volume", settings.masterVolumePercent + "%"},
                {"Audio Mute", settings.muted ? "MUTED" : "ENABLED"},
                {"Camera Shake", settings.cameraShake ? "ON" : "OFF"},
                {"Show FPS Counter", settings.showFps ? "ON" : "OFF"}
        };

        for (int i = 0; i < rows.length; i++) {
            Rectangle rect = UiLayout.OPTIONS_ROWS[i];
            boolean active = session.optionsCursor == i || rect.contains(mx, my);
            g.setColor(active ? new Color(245, 205, 95, 45) : UiStyle.PANEL_BG_LIGHT);
            g.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 10, 10);
            g.setColor(active ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_MUTED);
            g.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 10, 10);

            g.setFont(SUB_FONT);
            UiStyle.drawShadowText(g, rows[i][0], rect.x + 22, rect.y + 32, active ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY);

            String val = "◀   " + rows[i][1] + "   ▶";
            int valW = g.getFontMetrics().stringWidth(val);
            UiStyle.drawShadowText(g, val, rect.x + rect.width - valW - 24, rect.y + 32, UiStyle.TEXT_PRIMARY);
        }

        drawButton(g, UiLayout.OPT_BTN_APPLY, "Apply & Save", UiLayout.OPT_BTN_APPLY.contains(mx, my), SUB_FONT);
        drawButton(g, UiLayout.OPT_BTN_RESET, "Reset Defaults", UiLayout.OPT_BTN_RESET.contains(mx, my), SUB_FONT);
        drawButton(g, UiLayout.OPT_BTN_BACK, "Back [Esc]", UiLayout.OPT_BTN_BACK.contains(mx, my), SUB_FONT);
    }

    public void drawGameOverOverlay(Graphics2D g, AssetManager assets, InputState input) {
        g.setColor(new Color(25, 0, 0, 175));
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        int cx = GameConfig.SCREEN_WIDTH / 2;
        UiStyle.drawCenteredShadowText(g, "YOU HAVE FALLEN", cx, GameConfig.SCREEN_HEIGHT / 2 - 20, assets.titleFont(), UiStyle.HP_RED);

        int mx = input.mouseX();
        int my = input.mouseY();
        drawButton(g, UiLayout.GAMEOVER_BTN_RESPAWN, "Respawn [Enter]", UiLayout.GAMEOVER_BTN_RESPAWN.contains(mx, my), SUB_FONT);
        drawButton(g, UiLayout.GAMEOVER_BTN_TITLE, "Return to Title", UiLayout.GAMEOVER_BTN_TITLE.contains(mx, my), SUB_FONT);
    }

    private static void drawButton(Graphics2D g, Rectangle rect, String label, boolean highlighted, Font font) {
        g.setColor(highlighted ? new Color(245, 205, 95, 58) : UiStyle.PANEL_BG_LIGHT);
        g.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 10, 10);
        g.setColor(highlighted ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_MUTED);
        g.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 10, 10);
        UiStyle.drawCenteredShadowText(
                g,
                label,
                rect.x + rect.width / 2,
                rect.y + rect.height / 2 + 6,
                font,
                highlighted ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY
        );
    }

    private static String colorLabel(int index) {
        return index == OutfitColorPalette.ORIGINAL ? "Original" : "Palette #" + index;
    }
}
