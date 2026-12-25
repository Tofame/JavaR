package com.javar.render;

import com.javar.engine.GameConfig;
import com.javar.engine.InputState;

import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferStrategy;
import java.util.function.Consumer;

/**
 * Triple-buffered AWT {@link Canvas} with aspect-ratio-preserving virtual viewport scaling
 * ({@code 1280x896} logical space) and automatic physical-to-logical mouse coordinate mapping
 * so clicks remain pixel-accurate in any windowed, maximized, or fullscreen resolution.
 */
public final class GameCanvas extends Canvas {

    private static final Color LETTERBOX_COLOR = new Color(8, 10, 16);

    private volatile double viewScale = 1.0;
    private volatile int viewOffsetX = 0;
    private volatile int viewOffsetY = 0;

    public GameCanvas(InputState input) {
        setPreferredSize(new Dimension(GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT));
        setMinimumSize(new Dimension(640, 448));
        setIgnoreRepaint(true);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false); // allow Tab key for Battle List target cycling

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                input.onKeyPressed(e.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent e) {
                input.onKeyReleased(e.getKeyCode());
            }
        });

        MouseAdapter mouseAdapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                input.onMouseMoved(toLogicalX(e.getX()), toLogicalY(e.getY()));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                input.onMouseMoved(toLogicalX(e.getX()), toLogicalY(e.getY()));
            }

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                input.onMousePressed(e.getButton(), toLogicalX(e.getX()), toLogicalY(e.getY()), e.getClickCount());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                input.onMouseReleased(e.getButton(), toLogicalX(e.getX()), toLogicalY(e.getY()));
            }
        };
        addMouseListener(mouseAdapter);
        addMouseMotionListener(mouseAdapter);
    }

    public int toLogicalX(int physicalX) {
        double s = viewScale;
        if (s <= 0) {
            return physicalX;
        }
        int lx = (int) Math.round((physicalX - viewOffsetX) / s);
        return Math.max(0, Math.min(GameConfig.SCREEN_WIDTH - 1, lx));
    }

    public int toLogicalY(int physicalY) {
        double s = viewScale;
        if (s <= 0) {
            return physicalY;
        }
        int ly = (int) Math.round((physicalY - viewOffsetY) / s);
        return Math.max(0, Math.min(GameConfig.SCREEN_HEIGHT - 1, ly));
    }

    public void renderFrame(Consumer<Graphics2D> painter, boolean syncToolkit) {
        int canvasW = getWidth();
        int canvasH = getHeight();
        if (canvasW <= 0 || canvasH <= 0) {
            return;
        }

        double sx = canvasW / (double) GameConfig.SCREEN_WIDTH;
        double sy = canvasH / (double) GameConfig.SCREEN_HEIGHT;
        double scale = Math.min(sx, sy);
        int viewW = (int) Math.round(GameConfig.SCREEN_WIDTH * scale);
        int viewH = (int) Math.round(GameConfig.SCREEN_HEIGHT * scale);
        int ox = (canvasW - viewW) / 2;
        int oy = (canvasH - viewH) / 2;

        this.viewScale = scale;
        this.viewOffsetX = ox;
        this.viewOffsetY = oy;

        BufferStrategy bs;
        try {
            bs = getBufferStrategy();
            if (bs == null) {
                createBufferStrategy(3);
                return;
            }
        } catch (IllegalStateException e) {
            return;
        }

        Graphics2D g = null;
        try {
            g = (Graphics2D) bs.getDrawGraphics();
            g.setColor(LETTERBOX_COLOR);
            g.fillRect(0, 0, canvasW, canvasH);

            AffineTransform saved = g.getTransform();
            g.setClip(ox, oy, viewW, viewH);
            g.translate(ox, oy);
            g.scale(scale, scale);

            UiStyle.enableQualityHints(g);
            painter.accept(g);

            g.setTransform(saved);
        } catch (IllegalStateException ignored) {
            // Peer recreated during fullscreen transition; next frame will recover cleanly
            return;
        } finally {
            if (g != null) {
                g.dispose();
            }
        }

        try {
            if (!bs.contentsLost()) {
                bs.show();
                if (syncToolkit) {
                    Toolkit.getDefaultToolkit().sync();
                }
            }
        } catch (IllegalStateException ignored) {
            // Ignore transient peer invalidation during display mode change
        }
    }
}
