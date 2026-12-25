package com.javar.render;

import com.javar.appearance.Direction;
import com.javar.appearance.PaperdollCompositor;
import com.javar.components.Appearance;
import com.javar.components.CharacterClass;
import com.javar.components.CombatState;
import com.javar.components.ConditionInstance;
import com.javar.components.ConditionSet;
import com.javar.components.Equipment;
import com.javar.components.Identity;
import com.javar.components.Inventory;
import com.javar.components.PlayerTag;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.ecs.World;
import com.javar.engine.AssetManager;
import com.javar.engine.AudioManager;
import com.javar.engine.GameClock;
import com.javar.engine.GameConfig;
import com.javar.engine.InputState;
import com.javar.engine.SessionState;
import com.javar.items.ItemInstance;
import com.javar.systems.EntitySpawners;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Renders the in-game RPG HUD: player portrait frame, HP/MP/XP bars, active conditions,
 * clickable bottom action hotbar with mouse hover highlights, and optional debug telemetry.
 */
public final class HudRenderer {

    private static final Font LABEL_FONT = new Font("SansSerif", Font.BOLD, 13);
    private static final Font TINY_FONT = new Font("SansSerif", Font.PLAIN, 11);

    public void render(Graphics2D g, World world, AssetManager assets, AudioManager audio, int currentFps) {
        SessionState session = world.requireResource(SessionState.class);
        InputState input = world.requireResource(InputState.class);
        int playerId = session.playerEntityId;
        if (!world.isAlive(playerId)) {
            return;
        }

        Stats stats = world.get(playerId, Stats.class);
        Identity identity = world.get(playerId, Identity.class);
        PlayerTag playerTag = world.get(playerId, PlayerTag.class);
        Inventory inv = world.get(playerId, Inventory.class);
        CombatState combat = world.get(playerId, CombatState.class);
        ConditionSet conds = world.get(playerId, ConditionSet.class);
        Appearance app = world.get(playerId, Appearance.class);
        Equipment equip = world.get(playerId, Equipment.class);

        drawPlayerFrame(g, assets, identity, playerTag, stats, inv, app, equip);
        drawActiveConditions(g, conds);
        drawActionHotbar(g, playerTag, combat, inv, audio, input.mouseX(), input.mouseY());

        if (session.showDebugOverlay) {
            drawDebugOverlay(g, world, assets, currentFps);
        }
    }

    private void drawPlayerFrame(
            Graphics2D g,
            AssetManager assets,
            Identity identity,
            PlayerTag playerTag,
            Stats stats,
            Inventory inv,
            Appearance app,
            Equipment equip
    ) {
        int x = 16;
        int y = 16;
        int w = 310;
        int h = 104;
        UiStyle.drawPanel(g, x, y, w, h, UiStyle.BORDER_GOLD);

        g.setColor(UiStyle.PANEL_BG_LIGHT);
        g.fillRoundRect(x + 10, y + 12, 76, 80, 10, 10);
        g.setColor(UiStyle.BORDER_MUTED);
        g.drawRoundRect(x + 10, y + 12, 76, 80, 10, 10);
        if (app != null) {
            BufferedImage sheet = EntitySpawners.resolveAppearanceSheet(app, equip, assets);
            BufferedImage idleDown = PaperdollCompositor.extractFrame(sheet, Direction.DOWN, 0);
            g.drawImage(idleDown, x + 16, y + 18, 64, 64, null);
        }

        int tx = x + 98;
        g.setFont(LABEL_FONT);
        String title = (identity != null ? identity.name : "Hero")
                + "  Lv." + (stats != null ? stats.level : 1)
                + (playerTag != null ? " " + playerTag.characterClass.displayName : "");
        UiStyle.drawShadowText(g, title, tx, y + 26, UiStyle.ACCENT_GOLD);

        if (stats != null) {
            UiStyle.drawBar(g, tx, y + 34, 196, 15, stats.healthRatio(), UiStyle.healthBarColor(stats.healthRatio()), new Color(35, 18, 22));
            g.setFont(TINY_FONT);
            UiStyle.drawShadowText(g, "HP " + stats.health + " / " + stats.effectiveMaxHealth(), tx + 6, y + 46, Color.WHITE);

            UiStyle.drawBar(g, tx, y + 54, 196, 14, stats.manaRatio(), UiStyle.MP_BLUE, new Color(18, 22, 40));
            UiStyle.drawShadowText(g, "MP " + stats.mana + " / " + stats.effectiveMaxMana(), tx + 6, y + 65, Color.WHITE);

            double xpRatio = stats.xpToNextLevel > 0 ? (double) stats.xp / stats.xpToNextLevel : 0;
            UiStyle.drawBar(g, tx, y + 73, 196, 9, xpRatio, UiStyle.XP_PURPLE, new Color(28, 18, 38));
        }

        if (inv != null) {
            g.setFont(TINY_FONT);
            UiStyle.drawShadowText(g, "Gold: " + inv.gold + "g   ATK: " + (stats != null ? stats.effectiveAttack() : 0)
                    + "   DEF: " + (stats != null ? stats.effectiveDefense() : 0), tx, y + 96, UiStyle.TEXT_MUTED);
        }
    }

    private void drawActiveConditions(Graphics2D g, ConditionSet conds) {
        if (conds == null || conds.active.isEmpty()) {
            return;
        }
        int x = 16;
        int y = 128;
        g.setFont(TINY_FONT);
        for (ConditionInstance c : conds.active) {
            String label = c.type.name().replace('_', ' ') + (c.infinite ? "" : String.format(" %.0fs", c.remainingDuration));
            int w = Math.max(88, g.getFontMetrics().stringWidth(label) + 16);
            UiStyle.drawPanel(g, x, y, w, 22, UiStyle.BORDER_MUTED);
            UiStyle.drawShadowText(g, label, x + 8, y + 15, UiStyle.ACCENT_GOLD);
            x += w + 8;
        }
    }

    private void drawActionHotbar(
            Graphics2D g,
            PlayerTag playerTag,
            CombatState combat,
            Inventory inv,
            AudioManager audio,
            int mx,
            int my
    ) {
        UiStyle.drawPanel(g, UiLayout.HOTBAR_X, UiLayout.HOTBAR_Y, UiLayout.HOTBAR_W, UiLayout.HOTBAR_H, UiStyle.BORDER_GOLD);

        CharacterClass cls = playerTag != null ? playerTag.characterClass : CharacterClass.WARRIOR;
        int potions = countItem(inv, "health_potion");
        int crystals = countItem(inv, "mana_crystal");

        String skillSub = (combat != null && combat.skillCooldown > 0)
                ? String.format("%.1fs", combat.skillCooldown)
                : cls.skillManaCost + " MP";

        String[][] slots = {
                {"[Space/R]", "Attack"},
                {"[Q]", cls.skillName + " (" + skillSub + ")"},
                {"[H]", "HP Pot x" + potions},
                {"[F]", "MP Cry x" + crystals},
                {"[I]", "Gear & Bag"},
                {"[E]", "Interact"},
                {"[M]", audio.isMuted() ? "Muted" : "Audio On"}
        };

        for (int i = 0; i < slots.length; i++) {
            Rectangle rect = UiLayout.HOTBAR_SLOTS[i];
            boolean hovered = rect.contains(mx, my);
            if (hovered) {
                g.setColor(new Color(245, 205, 95, 55));
                g.fillRoundRect(rect.x + 3, rect.y + 3, rect.width - 6, rect.height - 6, 10, 10);
            }
            if (i > 0) {
                g.setColor(UiStyle.BORDER_MUTED);
                g.drawLine(rect.x, rect.y + 8, rect.x, rect.y + rect.height - 8);
            }
            g.setFont(TINY_FONT);
            UiStyle.drawShadowText(g, slots[i][0], rect.x + 10, rect.y + 21, UiStyle.ACCENT_GOLD);
            g.setFont(LABEL_FONT);
            UiStyle.drawShadowText(g, slots[i][1], rect.x + 10, rect.y + 42, hovered ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_PRIMARY);
        }
    }

    private void drawDebugOverlay(Graphics2D g, World world, AssetManager assets, int currentFps) {
        SessionState session = world.requireResource(SessionState.class);
        GameClock clock = world.requireResource(GameClock.class);
        Transform tr = world.get(session.playerEntityId, Transform.class);

        int w = 250;
        int h = 112;
        int x = GameConfig.SCREEN_WIDTH - w - 16;
        int y = 16;
        UiStyle.drawPanel(g, x, y, w, h, UiStyle.BORDER_MUTED);
        g.setFont(TINY_FONT);

        int ty = y + 22;
        UiStyle.drawShadowText(g, "FPS: " + currentFps + "  |  Time: " + String.format("%.1fs", clock.elapsedSeconds), x + 12, ty, UiStyle.ACCENT_GOLD);
        ty += 18;
        UiStyle.drawShadowText(g, "ECS Entities: " + world.entityCount(), x + 12, ty, UiStyle.TEXT_PRIMARY);
        ty += 18;
        UiStyle.drawShadowText(g, "Paperdoll Cache: " + assets.paperdollCompositor().cacheSize(), x + 12, ty, UiStyle.TEXT_PRIMARY);
        ty += 18;
        if (tr != null) {
            int col = (int) Math.floor(tr.x / GameConfig.TILE_SIZE);
            int row = (int) Math.floor(tr.y / GameConfig.TILE_SIZE);
            UiStyle.drawShadowText(g, String.format("Tile: (%d, %d)  Px: (%.0f, %.0f)", col, row, tr.x, tr.y), x + 12, ty, UiStyle.TEXT_MUTED);
            ty += 18;
        }
        UiStyle.drawShadowText(g, "[C] Colliders: " + (session.showColliders ? "ON" : "OFF") + "  [T/F3] Hide", x + 12, ty, UiStyle.TEXT_MUTED);
    }

    private static int countItem(Inventory inv, String itemId) {
        if (inv == null) {
            return 0;
        }
        ItemInstance item = inv.findById(itemId);
        return item == null ? 0 : item.quantity();
    }
}
