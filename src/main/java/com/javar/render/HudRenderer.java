package com.javar.render;

import com.javar.appearance.Direction;
import com.javar.appearance.PaperdollCompositor;
import com.javar.components.Appearance;
import com.javar.components.ConditionInstance;
import com.javar.components.ConditionSet;
import com.javar.components.Equipment;
import com.javar.components.Identity;
import com.javar.components.Inventory;
import com.javar.components.MonsterMeta;
import com.javar.components.PlayerTag;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.ecs.EntityId;
import com.javar.ecs.World;
import com.javar.engine.AssetManager;
import com.javar.engine.AudioManager;
import com.javar.engine.DragState;
import com.javar.engine.GameClock;
import com.javar.engine.GameConfig;
import com.javar.engine.GameSettings;
import com.javar.engine.SessionState;
import com.javar.items.ItemDefinition;
import com.javar.items.ItemInstance;
import com.javar.items.ItemRegistry;
import com.javar.spells.ActionBar;
import com.javar.spells.ActionBarSlot;
import com.javar.spells.SpellDefinition;
import com.javar.spells.SpellRegistry;
import com.javar.systems.EntitySpawners;
import com.javar.ui.UiContext;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Renders the in-game RPG HUD: player portrait frame, top-center Target Frame,
 * modular draggable/dockable {@code UiWindowManager} windows, 6-slot Action Bar,
 * hover tooltips, and live drag ghost icon.
 */
public final class HudRenderer {

    private static final Font LABEL_FONT = new Font("SansSerif", Font.BOLD, 13);
    private static final Font TINY_FONT = new Font("SansSerif", Font.PLAIN, 11);
    private static final Font KEY_FONT = new Font("SansSerif", Font.BOLD, 11);

    public void render(Graphics2D g, UiContext ctx, int currentFps) {
        World world = ctx.world;
        SessionState session = ctx.session;
        int playerId = session.playerEntityId;
        if (!world.isAlive(playerId)) {
            return;
        }

        ctx.clearHoveredItem();

        Stats stats = world.get(playerId, Stats.class);
        Identity identity = world.get(playerId, Identity.class);
        PlayerTag playerTag = world.get(playerId, PlayerTag.class);
        Inventory inv = world.get(playerId, Inventory.class);
        ConditionSet conds = world.get(playerId, ConditionSet.class);
        Appearance app = world.get(playerId, Appearance.class);
        Equipment equip = world.get(playerId, Equipment.class);

        int mx = ctx.mouseX();
        int my = ctx.mouseY();

        drawPlayerFrame(g, ctx.assets, identity, playerTag, stats, inv, app, equip);
        drawActiveConditions(g, conds);
        drawTargetFrame(g, world, session, mx, my);
        drawBossHealthBar(g, world, session);
        drawSpellActionBar(g, world, session, playerId, ctx.audio, mx, my);

        // Render all docked & floating draggable MiniWindows (Equipment, Backpacks, Battle List, Skills, ...)
        ctx.windows.render(g, ctx);

        GameSettings settings = ctx.settings;
        if (settings != null && settings.showFps && !session.showDebugOverlay) {
            g.setFont(KEY_FONT);
            UiStyle.drawShadowText(g, "FPS: " + currentFps, 18, GameConfig.SCREEN_HEIGHT - 16, UiStyle.ACCENT_GOLD);
        }

        if (session.showDebugOverlay) {
            drawDebugOverlay(g, world, ctx.assets, currentFps);
        }

        if (ctx.hoveredItem() != null && !session.drag.dragging && !ctx.windows.isDraggingAnyWindow()) {
            drawItemTooltip(g, ctx.hoveredItem(), mx, my);
        }

        drawDragGhost(g, ctx.assets, session, mx, my);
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

    private void drawTargetFrame(Graphics2D g, World world, SessionState session, int mx, int my) {
        int targetId = session.lockedTargetId;
        if (!EntityId.isValid(targetId) || !world.isAlive(targetId)) {
            return;
        }
        Identity id = world.get(targetId, Identity.class);
        Stats st = world.get(targetId, Stats.class);
        if (id == null || st == null) {
            return;
        }

        int w = 290;
        int h = 62;
        int x = UiLayout.SIDEBAR_X / 2 - w / 2;
        int y = 16;
        UiStyle.drawPanel(g, x, y, w, h, new Color(220, 62, 62));

        g.setFont(LABEL_FONT);
        UiStyle.drawShadowText(g, "⚔ " + id.name, x + 14, y + 23, new Color(255, 130, 130));
        g.setFont(TINY_FONT);
        UiStyle.drawShadowText(g, "AUTO-ATTACK", x + 150, y + 22, UiStyle.ACCENT_GOLD);

        UiStyle.drawBar(g, x + 14, y + 32, w - 28, 18, st.healthRatio(), UiStyle.healthBarColor(st.healthRatio()), new Color(35, 16, 20));
        UiStyle.drawShadowText(g, st.health + " / " + st.effectiveMaxHealth() + " HP", x + 22, y + 45, Color.WHITE);

        Rectangle clr = UiLayout.TARGET_CLEAR_BTN;
        g.setColor(clr.contains(mx, my) ? new Color(220, 60, 60, 180) : new Color(40, 20, 25, 190));
        g.fillRoundRect(clr.x, clr.y, clr.width, clr.height, 6, 6);
        g.setColor(Color.WHITE);
        g.drawString("×", clr.x + 8, clr.y + 16);
    }

    private void drawBossHealthBar(Graphics2D g, World world, SessionState session) {
        Transform pTr = world.get(session.playerEntityId, Transform.class);
        if (pTr == null) {
            return;
        }
        final int[] bossId = {EntityId.INVALID};
        world.forEach(MonsterMeta.class, Stats.class, Transform.class, (id, meta, st, tr) -> {
            if (!meta.isBoss || st.health <= 0) {
                return;
            }
            if (Math.hypot(tr.x - pTr.x, tr.y - pTr.y) <= 580.0) {
                bossId[0] = id;
            }
        });
        if (!EntityId.isValid(bossId[0])) {
            return;
        }
        Identity bIdent = world.require(bossId[0], Identity.class);
        Stats bStats = world.require(bossId[0], Stats.class);

        int w = 460;
        int h = 50;
        int x = UiLayout.SIDEBAR_X / 2 - w / 2;
        int y = EntityId.isValid(session.lockedTargetId) ? 86 : 16;
        UiStyle.drawPanel(g, x, y, w, h, new Color(230, 45, 60));

        g.setFont(LABEL_FONT);
        UiStyle.drawCenteredShadowText(g, "☠  " + bIdent.name.toUpperCase() + "  ☠", x + w / 2, y + 19, LABEL_FONT, new Color(255, 115, 120));
        UiStyle.drawBar(g, x + 14, y + 26, w - 28, 16, bStats.healthRatio(), new Color(215, 35, 50), new Color(35, 12, 18));
        g.setFont(TINY_FONT);
        UiStyle.drawCenteredShadowText(g, bStats.health + " / " + bStats.effectiveMaxHealth() + " HP", x + w / 2, y + 38, TINY_FONT, Color.WHITE);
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

    private void drawSpellActionBar(
            Graphics2D g,
            World world,
            SessionState session,
            int playerId,
            AudioManager audio,
            int mx,
            int my
    ) {
        ActionBar bar = session.actionBar;

        g.setFont(TINY_FONT);
        String hint = bar.isRebinding()
                ? "PRESS ANY KEY TO BIND SLOT #" + (bar.rebindingSlotIndex() + 1) + "  (Esc to cancel)"
                : "Drag window titlebars to float/dock  •  Drag items between Doll, Bags, Map & Bar  •  R-Click Bar: Rebind";
        UiStyle.drawCenteredShadowText(
                g,
                hint,
                UiLayout.SIDEBAR_X / 2,
                UiLayout.HOTBAR_Y - 8,
                TINY_FONT,
                bar.isRebinding() ? UiStyle.ACCENT_GOLD : UiStyle.TEXT_MUTED
        );

        UiStyle.drawPanel(g, UiLayout.HOTBAR_X, UiLayout.HOTBAR_Y, UiLayout.HOTBAR_W, UiLayout.HOTBAR_H, UiStyle.BORDER_GOLD);

        for (int i = 0; i < bar.slotCount(); i++) {
            ActionBarSlot slot = bar.slot(i);
            Rectangle rect = UiLayout.SPELL_BAR_SLOTS[i];
            boolean hovered = rect.contains(mx, my);
            boolean rebinding = bar.rebindingSlotIndex() == i;

            String title = "?";
            String sub = "";
            Color accent = UiStyle.BORDER_MUTED;
            double remCd = 0;

            if (slot.kind == ActionBarSlot.Kind.SPELL) {
                SpellDefinition spell = SpellRegistry.get(slot.actionId);
                if (spell != null) {
                    title = spell.shortLabel();
                    accent = spell.badgeColor();
                    remCd = bar.remainingCooldown(spell.id());
                    sub = remCd > 0 ? String.format("%.1fs", remCd) : (spell.manaCost() + " MP");
                }
            } else {
                ItemDefinition def = ItemRegistry.get(slot.actionId);
                int count = EntitySpawners.countPlayerItem(world, playerId, slot.actionId);
                title = def.id().equals("health_potion") ? "HP Pot" : (def.id().equals("mana_crystal") ? "MP Cry" : def.name());
                if (title.length() > 9) {
                    title = title.substring(0, 8) + "…";
                }
                accent = def.id().equals("health_potion") ? UiStyle.HP_RED : UiStyle.MP_BLUE;
                sub = "x" + count;
            }

            g.setColor(rebinding ? new Color(245, 195, 60, 85) : (hovered ? new Color(255, 255, 255, 36) : UiStyle.PANEL_BG_LIGHT));
            g.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);

            g.setColor(accent);
            g.fillRoundRect(rect.x + 2, rect.y + 2, rect.width - 4, 5, 4, 4);

            g.setColor(rebinding ? UiStyle.ACCENT_GOLD : (hovered ? Color.WHITE : UiStyle.BORDER_MUTED));
            g.setStroke(new BasicStroke(rebinding ? 2.5f : 1.2f));
            g.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 8, 8);
            g.setStroke(new BasicStroke(1f));

            if (remCd > 0) {
                g.setColor(new Color(0, 0, 0, 120));
                g.fillRoundRect(rect.x + 1, rect.y + 1, rect.width - 2, rect.height - 2, 8, 8);
            }

            String keyText = rebinding ? "..." : ActionBar.keyLabel(slot.keyCode);
            g.setFont(KEY_FONT);
            UiStyle.drawShadowText(g, "[" + keyText + "]", rect.x + 6, rect.y + 21, UiStyle.ACCENT_GOLD);

            g.setFont(LABEL_FONT);
            UiStyle.drawShadowText(g, title, rect.x + 6, rect.y + 40, UiStyle.TEXT_PRIMARY);
            g.setFont(TINY_FONT);
            UiStyle.drawShadowText(g, sub, rect.x + 6, rect.y + 55, remCd > 0 ? UiStyle.HP_YELLOW : UiStyle.TEXT_MUTED);
        }

        drawUtilButton(g, UiLayout.HUD_BTN_STATS, "[K]", "Stats", UiLayout.HUD_BTN_STATS.contains(mx, my));
        drawUtilButton(g, UiLayout.HUD_BTN_MUTE, "[M]", audio.isMuted() ? "Mute" : "Audio", UiLayout.HUD_BTN_MUTE.contains(mx, my));
        drawUtilButton(g, UiLayout.HUD_BTN_OPTIONS, "[O]", "Opts", UiLayout.HUD_BTN_OPTIONS.contains(mx, my));
    }

    private void drawDragGhost(Graphics2D g, AssetManager assets, SessionState session, int mx, int my) {
        DragState drag = session.drag;
        if (!drag.dragging) {
            return;
        }
        if (drag.item != null) {
            BufferedImage icon = assets.getRawImage(drag.item.definition().iconPath());
            g.setColor(new Color(245, 205, 95, 110));
            g.fillRoundRect(mx - 22, my - 22, 44, 44, 8, 8);
            g.setColor(drag.item.definition().rarity().color);
            g.drawRoundRect(mx - 22, my - 22, 44, 44, 8, 8);
            if (icon != null) {
                g.drawImage(icon, mx - 18, my - 18, 36, 36, null);
            }
        } else if (drag.source == DragState.Source.ACTION_BAR) {
            ActionBarSlot slot = session.actionBar.slot(drag.slotIndex);
            g.setColor(new Color(245, 205, 95, 160));
            g.fillRoundRect(mx - 36, my - 18, 72, 36, 8, 8);
            g.setColor(Color.WHITE);
            g.drawRoundRect(mx - 36, my - 18, 72, 36, 8, 8);
            g.setFont(KEY_FONT);
            UiStyle.drawShadowText(g, slot.actionId, mx - 30, my + 4, Color.WHITE);
        }
    }

    private static void drawItemTooltip(Graphics2D g, ItemInstance item, int mx, int my) {
        ItemDefinition d = item.definition();
        List<String> lines = new ArrayList<>();
        if (d.slot() != null) {
            lines.add(d.rarity().label + "  •  " + d.slot().displayName());
        } else {
            lines.add(d.rarity().label + "  •  " + d.type().name());
        }
        if (item.isContainer()) lines.add("Container: " + item.containerCapacity() + " slots (Click to open)");
        if (d.attackBonus() != 0) lines.add("+" + d.attackBonus() + " Attack");
        if (d.defenseBonus() != 0) lines.add("+" + d.defenseBonus() + " Defense");
        if (d.maxHealthBonus() != 0) lines.add("+" + d.maxHealthBonus() + " Max HP");
        if (d.maxManaBonus() != 0) lines.add("+" + d.maxManaBonus() + " Max MP");
        if (d.critChanceBonus() != 0) lines.add("+" + d.critChanceBonus() + "% Crit Chance");
        if (d.moveSpeedBonusPct() != 0) lines.add("+" + d.moveSpeedBonusPct() + "% Move Speed");
        if (d.isRangedWeapon()) lines.add("Range: " + d.attackRange() + (d.requiresAmmo() ? " (Uses Arrows)" : " (Magic)"));
        if (d.appliesBurnOnHit()) lines.add("Effect: Ignites foes on hit");
        if (d.appliesSlowOnHit()) lines.add("Effect: Chills & slows foes on hit");
        if (d.healAmount() > 0) lines.add("Restores " + d.healAmount() + " HP");
        if (d.manaRestore() > 0) lines.add("Restores " + d.manaRestore() + " MP");
        lines.add(d.description());

        int w = 276;
        int h = 42 + lines.size() * 19;
        int tx = mx > GameConfig.SCREEN_WIDTH / 2 ? Math.max(12, mx - w - 16) : Math.min(GameConfig.SCREEN_WIDTH - w - 16, mx + 18);
        int ty = Math.min(GameConfig.SCREEN_HEIGHT - h - 16, Math.max(12, my - 10));

        UiStyle.drawPanel(g, tx, ty, w, h, d.rarity().color);
        g.setFont(LABEL_FONT);
        UiStyle.drawShadowText(g, d.name(), tx + 12, ty + 23, d.rarity().color);

        g.setFont(TINY_FONT);
        int ly = ty + 43;
        for (int i = 0; i < lines.size(); i++) {
            Color c = (i == 0 || i == lines.size() - 1) ? UiStyle.TEXT_MUTED : UiStyle.TEXT_PRIMARY;
            UiStyle.drawShadowText(g, lines.get(i), tx + 12, ly, c);
            ly += 19;
        }
    }

    private static void drawUtilButton(Graphics2D g, Rectangle rect, String key, String label, boolean hovered) {
        g.setColor(hovered ? new Color(245, 205, 95, 55) : UiStyle.PANEL_BG);
        g.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 10, 10);
        g.setColor(hovered ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_GOLD);
        g.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 10, 10);
        g.setFont(KEY_FONT);
        UiStyle.drawShadowText(g, key, rect.x + 8, rect.y + 22, UiStyle.ACCENT_GOLD);
        g.setFont(LABEL_FONT);
        UiStyle.drawShadowText(g, label, rect.x + 8, rect.y + 44, UiStyle.TEXT_PRIMARY);
    }

    private void drawDebugOverlay(Graphics2D g, World world, AssetManager assets, int currentFps) {
        SessionState session = world.requireResource(SessionState.class);
        GameClock clock = world.requireResource(GameClock.class);
        Transform tr = world.get(session.playerEntityId, Transform.class);

        int w = 250;
        int h = 108;
        int x = 16;
        int y = GameConfig.SCREEN_HEIGHT - h - 92;
        UiStyle.drawPanel(g, x, y, w, h, UiStyle.BORDER_MUTED);
        g.setFont(TINY_FONT);

        int ty = y + 20;
        UiStyle.drawShadowText(g, "FPS: " + currentFps + "  |  Time: " + String.format("%.1fs", clock.elapsedSeconds), x + 12, ty, UiStyle.ACCENT_GOLD);
        ty += 18;
        UiStyle.drawShadowText(g, "ECS Entities: " + world.entityCount() + "  |  Cache: " + assets.paperdollCompositor().cacheSize(), x + 12, ty, UiStyle.TEXT_PRIMARY);
        ty += 18;
        if (tr != null) {
            int col = (int) Math.floor(tr.x / GameConfig.TILE_SIZE);
            int row = (int) Math.floor(tr.y / GameConfig.TILE_SIZE);
            UiStyle.drawShadowText(g, String.format("Tile: (%d, %d)  Px: (%.0f, %.0f)", col, row, tr.x, tr.y), x + 12, ty, UiStyle.TEXT_MUTED);
            ty += 18;
        }
        UiStyle.drawShadowText(g, "[F10 / C] Colliders: " + (session.showColliders ? "ON" : "OFF") + "  [F9] Hide", x + 12, ty, UiStyle.TEXT_MUTED);
    }
}
