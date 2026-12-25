package com.javar.render;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Shared dark-fantasy RPG styling tokens and drawing primitives.
 */
public final class UiStyle {

    public static final Color PANEL_BG = new Color(16, 19, 28, 225);
    public static final Color PANEL_BG_LIGHT = new Color(28, 33, 48, 220);
    public static final Color BORDER_GOLD = new Color(196, 162, 92);
    public static final Color BORDER_MUTED = new Color(85, 95, 120);
    public static final Color TEXT_PRIMARY = new Color(240, 240, 245);
    public static final Color TEXT_MUTED = new Color(165, 175, 195);
    public static final Color ACCENT_GOLD = new Color(245, 205, 95);
    public static final Color HP_GREEN = new Color(56, 196, 92);
    public static final Color HP_YELLOW = new Color(224, 185, 52);
    public static final Color HP_RED = new Color(214, 58, 58);
    public static final Color MP_BLUE = new Color(68, 124, 240);
    public static final Color XP_PURPLE = new Color(168, 98, 240);

    private UiStyle() {
    }

    public static void enableQualityHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    public static void drawPanel(Graphics2D g, int x, int y, int w, int h, Color border) {
        g.setColor(PANEL_BG);
        g.fillRoundRect(x, y, w, h, 16, 16);
        g.setColor(border);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, 16, 16);
        g.setStroke(new BasicStroke(1f));
    }

    public static void drawBar(Graphics2D g, int x, int y, int w, int h, double ratio, Color fill, Color bg) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        g.setColor(bg);
        g.fillRoundRect(x, y, w, h, 6, 6);
        int fillW = (int) Math.round(w * clamped);
        if (fillW > 0) {
            g.setColor(fill);
            g.fillRoundRect(x, y, fillW, h, 6, 6);
        }
        g.setColor(new Color(0, 0, 0, 150));
        g.drawRoundRect(x, y, w, h, 6, 6);
    }

    public static void drawShadowText(Graphics2D g, String text, int x, int y, Color color) {
        g.setColor(new Color(0, 0, 0, 180));
        g.drawString(text, x + 2, y + 2);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    public static void drawCenteredShadowText(Graphics2D g, String text, int centerX, int y, Font font, Color color) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int x = centerX - fm.stringWidth(text) / 2;
        drawShadowText(g, text, x, y, color);
    }

    public static Color healthBarColor(double ratio) {
        if (ratio > 0.6) {
            return HP_GREEN;
        }
        if (ratio > 0.3) {
            return HP_YELLOW;
        }
        return HP_RED;
    }
}
