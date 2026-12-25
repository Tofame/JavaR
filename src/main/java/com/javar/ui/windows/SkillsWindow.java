package com.javar.ui.windows;

import com.javar.components.Equipment;
import com.javar.components.Inventory;
import com.javar.components.PlayerTag;
import com.javar.components.Stats;
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemInstance;
import com.javar.render.UiStyle;
import com.javar.ui.MiniWindow;
import com.javar.ui.UiContext;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Modular plug-in Character Skills & Stats mini-window (closable, collapsible, draggable).
 */
public final class SkillsWindow extends MiniWindow {

    private static final Font LABEL_FONT = new Font("SansSerif", Font.BOLD, 12);
    private static final Font VAL_FONT = new Font("SansSerif", Font.PLAIN, 12);

    public SkillsWindow() {
        super("skills", "Skills & Stats [K]", DEFAULT_WIDTH, 214, true);
        setVisible(false);
        setDocked(false);
        setPosition(20, 160);
    }

    @Override
    protected void renderContent(Graphics2D g, Rectangle content, UiContext ctx) {
        int pid = ctx.session.playerEntityId;
        if (!ctx.world.isAlive(pid)) {
            return;
        }
        Stats stats = ctx.world.get(pid, Stats.class);
        PlayerTag tag = ctx.world.get(pid, PlayerTag.class);
        Equipment equip = ctx.world.get(pid, Equipment.class);
        Inventory inv = ctx.world.get(pid, Inventory.class);
        if (stats == null) {
            return;
        }

        ItemInstance rh = equip != null ? equip.get(EquipmentSlot.RIGHT_HAND) : null;
        int range = (rh != null && rh.definition().isRangedWeapon()) ? rh.definition().attackRange() : 96;

        int x = content.x + 6;
        int y = content.y + 16;
        int gap = 21;

        drawRow(g, x, y, content.width - 12, "Class", tag != null ? tag.characterClass.displayName : "Hero", UiStyle.ACCENT_GOLD);
        y += gap;
        drawRow(g, x, y, content.width - 12, "Level", stats.level + "  (" + stats.xp + "/" + stats.xpToNextLevel + " XP)", UiStyle.XP_PURPLE);
        y += gap;
        drawRow(g, x, y, content.width - 12, "Attack", stats.effectiveAttack() + "  (+" + stats.equipAttack + ")", UiStyle.TEXT_PRIMARY);
        y += gap;
        drawRow(g, x, y, content.width - 12, "Defense", stats.effectiveDefense() + "  (+" + stats.equipDefense + ")", UiStyle.TEXT_PRIMARY);
        y += gap;
        drawRow(g, x, y, content.width - 12, "Crit Chance", stats.effectiveCritChance() + "%", new Color(255, 210, 85));
        y += gap;
        drawRow(g, x, y, content.width - 12, "Move Speed", "+" + stats.equipSpeedBonusPct + "%", new Color(135, 225, 255));
        y += gap;
        drawRow(g, x, y, content.width - 12, "Range", range + (range > 100 ? " (Ranged)" : " (Melee)"), UiStyle.TEXT_MUTED);
        y += gap;
        drawRow(g, x, y, content.width - 12, "Gold", (inv != null ? inv.gold : 0) + "g", UiStyle.ACCENT_GOLD);
    }

    private static void drawRow(Graphics2D g, int x, int y, int width, String label, String value, Color valColor) {
        g.setFont(LABEL_FONT);
        UiStyle.drawShadowText(g, label, x, y, UiStyle.TEXT_MUTED);
        g.setFont(VAL_FONT);
        int vw = g.getFontMetrics().stringWidth(value);
        UiStyle.drawShadowText(g, value, x + width - vw, y, valColor);
    }
}
