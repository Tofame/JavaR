package com.javar.appearance;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Generates crisp 128x96 (4 directions x 3 walk frames of 32x32) pixel-art sprite sheets
 * for Wolves, Dire Wolves, and the Bloodmoon Werewolf Boss.
 */
public final class ProceduralSprites {

    private ProceduralSprites() {
    }

    public static BufferedImage generate(String key) {
        return switch (key) {
            case "procedural:wolf" -> buildWolfSheet(
                    new Color(145, 148, 156), new Color(96, 98, 108), new Color(205, 208, 215), new Color(255, 195, 55));
            case "procedural:dire_wolf" -> buildWolfSheet(
                    new Color(52, 54, 64), new Color(28, 30, 38), new Color(130, 138, 155), new Color(255, 65, 55));
            case "procedural:werewolf_boss" -> buildWerewolfBossSheet();
            default -> null;
        };
    }

    private static BufferedImage buildWolfSheet(Color furMain, Color furDark, Color furLight, Color eyeCol) {
        BufferedImage sheet = new BufferedImage(128, 96, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        try {
            for (Direction dir : Direction.values()) {
                int col = dir.sheetColumn();
                for (int row = 0; row < 3; row++) {
                    int ox = col * 32;
                    int oy = row * 32;
                    int stride = (row == 1) ? 2 : (row == 2 ? -2 : 0);
                    drawWolfFrame(g, ox, oy, dir, stride, furMain, furDark, furLight, eyeCol);
                }
            }
        } finally {
            g.dispose();
        }
        return sheet;
    }

    private static void drawWolfFrame(
            Graphics2D g, int ox, int oy, Direction dir, int stride,
            Color furMain, Color furDark, Color furLight, Color eyeCol
    ) {
        Color outline = new Color(18, 18, 24);
        // Subtle ground shadow
        g.setColor(new Color(0, 0, 0, 75));
        g.fillOval(ox + 6, oy + 24, 20, 6);

        if (dir == Direction.LEFT || dir == Direction.RIGHT) {
            boolean right = (dir == Direction.RIGHT);
            int headX = right ? ox + 19 : ox + 4;
            int tailX = right ? ox + 3 : ox + 23;

            // Legs (animated stride)
            g.setColor(furDark);
            g.fillRect(ox + 10 + stride, oy + 20, 3, 7);
            g.fillRect(ox + 19 - stride, oy + 20, 3, 7);
            g.setColor(furMain);
            g.fillRect(ox + 12 - stride, oy + 20, 3, 7);
            g.fillRect(ox + 17 + stride, oy + 20, 3, 7);

            // Bushy tail
            g.setColor(furDark);
            g.fillOval(tailX, oy + 12 + (stride / 2), 7, 5);
            g.setColor(furLight);
            g.fillRect(tailX + (right ? 1 : 4), oy + 13, 2, 2);

            // Body torso
            g.setColor(outline);
            g.fillRoundRect(ox + 7, oy + 12, 18, 11, 5, 5);
            g.setColor(furMain);
            g.fillRoundRect(ox + 8, oy + 13, 16, 9, 4, 4);
            g.setColor(furLight);
            g.fillRect(ox + 10, oy + 19, 12, 2); // belly

            // Head & ears
            g.setColor(outline);
            g.fillRoundRect(headX, oy + 8, 10, 9, 4, 4);
            g.setColor(furMain);
            g.fillRoundRect(headX + 1, oy + 9, 8, 7, 3, 3);
            // Pointed ear
            g.setColor(furDark);
            g.fillRect(headX + (right ? 2 : 5), oy + 6, 3, 3);
            // Snout
            g.setColor(furLight);
            g.fillRect(headX + (right ? 8 : -1), oy + 13, 3, 3);
            // Glowing eye
            g.setColor(eyeCol);
            g.fillRect(headX + (right ? 6 : 2), oy + 11, 2, 2);
        } else {
            // UP or DOWN
            boolean down = (dir == Direction.DOWN);
            // Legs
            g.setColor(furDark);
            g.fillRect(ox + 10, oy + 21 + stride, 4, 6);
            g.fillRect(ox + 18, oy + 21 - stride, 4, 6);

            // Body
            g.setColor(outline);
            g.fillRoundRect(ox + 9, oy + 11, 14, 13, 6, 6);
            g.setColor(furMain);
            g.fillRoundRect(ox + 10, oy + 12, 12, 11, 5, 5);

            // Head
            g.setColor(outline);
            g.fillRoundRect(ox + 9, oy + (down ? 7 : 6), 14, 10, 5, 5);
            g.setColor(furMain);
            g.fillRoundRect(ox + 10, oy + (down ? 8 : 7), 12, 8, 4, 4);

            // Ears
            g.setColor(furDark);
            g.fillRect(ox + 10, oy + 4, 3, 4);
            g.fillRect(ox + 19, oy + 4, 3, 4);

            if (down) {
                g.setColor(furLight);
                g.fillRect(ox + 13, oy + 13, 6, 4); // muzzle
                g.setColor(outline);
                g.fillRect(ox + 15, oy + 15, 2, 2); // nose
                g.setColor(eyeCol);
                g.fillRect(ox + 12, oy + 10, 2, 2);
                g.fillRect(ox + 18, oy + 10, 2, 2);
            } else {
                // Tail wagging on back
                g.setColor(furLight);
                g.fillRect(ox + 14 + stride, oy + 19, 4, 6);
            }
        }
    }

    private static BufferedImage buildWerewolfBossSheet() {
        BufferedImage sheet = new BufferedImage(128, 96, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        try {
            Color outline = new Color(15, 10, 18);
            Color fur = new Color(56, 46, 62);
            Color furDark = new Color(32, 24, 38);
            Color mane = new Color(92, 74, 98);
            Color crimson = new Color(255, 42, 55);
            Color claw = new Color(235, 225, 225);

            for (Direction dir : Direction.values()) {
                int col = dir.sheetColumn();
                for (int row = 0; row < 3; row++) {
                    int ox = col * 32;
                    int oy = row * 32;
                    int stride = (row == 1) ? 2 : (row == 2 ? -2 : 0);

                    // Bloodmoon shadow aura
                    g.setColor(new Color(180, 20, 35, 95));
                    g.fillOval(ox + 4, oy + 25, 24, 6);

                    // Muscular legs
                    g.setColor(furDark);
                    g.fillRect(ox + 9, oy + 21 + stride, 5, 8);
                    g.fillRect(ox + 18, oy + 21 - stride, 5, 8);

                    // Hulking torso & broad shoulders
                    g.setColor(outline);
                    g.fillRoundRect(ox + 6, oy + 9, 20, 15, 7, 7);
                    g.setColor(fur);
                    g.fillRoundRect(ox + 7, oy + 10, 18, 13, 6, 6);
                    g.setColor(mane);
                    g.fillRoundRect(ox + 8, oy + 10, 16, 6, 4, 4);

                    // Long clawed arms
                    g.setColor(furDark);
                    g.fillRect(ox + 3, oy + 12 - stride, 4, 11);
                    g.fillRect(ox + 25, oy + 12 + stride, 4, 11);
                    g.setColor(claw);
                    g.fillRect(ox + 3, oy + 22 - stride, 4, 2);
                    g.fillRect(ox + 25, oy + 22 + stride, 4, 2);

                    // Wolf Boss Head + tall ears
                    g.setColor(outline);
                    g.fillRoundRect(ox + 9, oy + 3, 14, 10, 4, 4);
                    g.setColor(fur);
                    g.fillRoundRect(ox + 10, oy + 4, 12, 8, 3, 3);
                    g.setColor(furDark);
                    g.fillRect(ox + 9, oy + 0, 3, 4);
                    g.fillRect(ox + 20, oy + 0, 3, 4);

                    // Glowing crimson eyes (visible when not facing UP)
                    if (dir != Direction.UP) {
                        g.setColor(crimson);
                        if (dir == Direction.LEFT) {
                            g.fillRect(ox + 11, oy + 7, 2, 2);
                        } else if (dir == Direction.RIGHT) {
                            g.fillRect(ox + 19, oy + 7, 2, 2);
                        } else {
                            g.fillRect(ox + 12, oy + 7, 2, 2);
                            g.fillRect(ox + 18, oy + 7, 2, 2);
                            // Crimson fangs
                            g.setColor(claw);
                            g.fillRect(ox + 13, oy + 11, 2, 2);
                            g.fillRect(ox + 17, oy + 11, 2, 2);
                        }
                    }
                }
            }
        } finally {
            g.dispose();
        }
        return sheet;
    }
}
