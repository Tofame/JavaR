package com.javar.ui.windows;

import com.javar.components.Faction;
import com.javar.components.Identity;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.ecs.EntityId;
import com.javar.engine.SoundId;
import com.javar.render.UiStyle;
import com.javar.ui.MiniWindow;
import com.javar.ui.UiContext;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draggable, collapsible, dockable Battle List mini-window displaying nearby monsters
 * with live HP bars. Click any row to target-lock/unlock for auto-attack and spells.
 */
public final class BattleListWindow extends MiniWindow {

    private static final int MAX_ROWS = 5;
    private static final int ROW_H = 34;
    private static final int ROW_GAP = 4;
    private static final Font TINY_FONT = new Font("SansSerif", Font.PLAIN, 11);

    public BattleListWindow() {
        super("battle_list", "Battle List [Tab]", DEFAULT_WIDTH, TITLE_BAR_HEIGHT + 16 + MAX_ROWS * (ROW_H + ROW_GAP), false);
    }

    @Override
    protected void renderContent(Graphics2D g, Rectangle content, UiContext ctx) {
        Transform playerTr = ctx.world.get(ctx.session.playerEntityId, Transform.class);
        if (playerTr == null) {
            return;
        }

        List<MonsterEntry> monsters = new ArrayList<>();
        ctx.world.forEach(Identity.class, Stats.class, Transform.class, (id, identity, stats, tr) -> {
            if (identity.faction != Faction.MONSTER || stats.health <= 0) {
                return;
            }
            double dist = Math.hypot(tr.x - playerTr.x, tr.y - playerTr.y);
            if (dist <= 650.0) {
                monsters.add(new MonsterEntry(id, identity.name, stats, dist));
            }
        });
        monsters.sort(Comparator.comparingDouble(MonsterEntry::dist));

        ctx.session.battleListEntries.clear();
        int count = Math.min(monsters.size(), MAX_ROWS);
        for (int i = 0; i < count; i++) {
            ctx.session.battleListEntries.add(monsters.get(i).id);
        }

        if (count == 0) {
            g.setFont(TINY_FONT);
            UiStyle.drawShadowText(g, "No hostiles nearby", content.x + 8, content.y + 20, UiStyle.TEXT_MUTED);
            return;
        }

        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        for (int i = 0; i < count; i++) {
            MonsterEntry m = monsters.get(i);
            Rectangle row = rowRect(content, i);
            boolean targeted = m.id == ctx.session.lockedTargetId;
            boolean hovered = row.contains(mx, my);

            g.setColor(targeted ? new Color(180, 35, 35, 115) : (hovered ? new Color(255, 255, 255, 28) : UiStyle.PANEL_BG_LIGHT));
            g.fillRoundRect(row.x, row.y, row.width, row.height, 6, 6);
            g.setColor(targeted ? new Color(245, 70, 70) : UiStyle.BORDER_MUTED);
            g.drawRoundRect(row.x, row.y, row.width, row.height, 6, 6);

            g.setFont(TINY_FONT);
            UiStyle.drawShadowText(g, (targeted ? "⚔ " : "") + m.name, row.x + 8, row.y + 14, targeted ? Color.WHITE : UiStyle.TEXT_PRIMARY);
            UiStyle.drawBar(g, row.x + 8, row.y + 20, row.width - 16, 8, m.stats.healthRatio(), UiStyle.healthBarColor(m.stats.healthRatio()), new Color(25, 16, 20));
        }
    }

    @Override
    protected boolean onContentLeftPress(int px, int py, Rectangle content, UiContext ctx) {
        for (int i = 0; i < ctx.session.battleListEntries.size(); i++) {
            if (rowRect(content, i).contains(px, py)) {
                int targetId = ctx.session.battleListEntries.get(i);
                ctx.session.lockedTargetId = (ctx.session.lockedTargetId == targetId) ? EntityId.INVALID : targetId;
                ctx.audio.playSfx(SoundId.SFX_CURSOR);
                return true;
            }
        }
        return true;
    }

    private static Rectangle rowRect(Rectangle content, int i) {
        return new Rectangle(content.x + 2, content.y + 2 + i * (ROW_H + ROW_GAP), content.width - 4, ROW_H);
    }

    private record MonsterEntry(int id, String name, Stats stats, double dist) {
    }
}
