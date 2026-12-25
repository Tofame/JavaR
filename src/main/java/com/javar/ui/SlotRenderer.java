package com.javar.ui;

import com.javar.engine.AssetManager;
import com.javar.items.ItemInstance;
import com.javar.render.UiStyle;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Shared item-slot box renderer used by Equipment Doll and Container windows.
 */
public final class SlotRenderer {

    private static final Font KEY_FONT = new Font("SansSerif", Font.BOLD, 11);
    private static final Font MICRO_FONT = new Font("SansSerif", Font.BOLD, 10);

    private SlotRenderer() {
    }

    public static void drawSlot(
            Graphics2D g,
            AssetManager assets,
            Rectangle rect,
            ItemInstance item,
            String emptyLabel,
            boolean hovered
    ) {
        g.setColor(hovered ? new Color(245, 205, 95, 55) : UiStyle.PANEL_BG_LIGHT);
        g.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 7, 7);

        Color border = hovered
                ? UiStyle.ACCENT_GOLD
                : (item != null ? item.definition().rarity().color : UiStyle.BORDER_MUTED);
        g.setColor(border);
        g.setStroke(new BasicStroke(item != null || hovered ? 1.8f : 1.0f));
        g.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 7, 7);
        g.setStroke(new BasicStroke(1f));

        if (item != null) {
            int pad = 7;
            int iconSize = Math.max(22, rect.width - pad * 2);
            BufferedImage icon = assets.getRawImage(item.definition().iconPath());
            if (icon != null) {
                g.drawImage(icon, rect.x + pad, rect.y + pad - 1, iconSize, iconSize, null);
            }
            if (item.isContainer()) {
                g.setFont(MICRO_FONT);
                UiStyle.drawShadowText(g, "BAG", rect.x + 4, rect.y + rect.height - 4, UiStyle.ACCENT_GOLD);
            }
            if (item.quantity() > 1) {
                g.setFont(KEY_FONT);
                String qty = Integer.toString(item.quantity());
                int qw = g.getFontMetrics().stringWidth(qty);
                UiStyle.drawShadowText(g, qty, rect.x + rect.width - qw - 4, rect.y + rect.height - 4, Color.WHITE);
            }
        } else if (emptyLabel != null && !emptyLabel.isEmpty()) {
            UiStyle.drawCenteredShadowText(g, emptyLabel, rect.x + rect.width / 2, rect.y + rect.height / 2 + 4, MICRO_FONT, UiStyle.TEXT_MUTED);
        }
    }
}
