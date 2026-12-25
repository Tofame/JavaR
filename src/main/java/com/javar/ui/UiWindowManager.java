package com.javar.ui;

import com.javar.engine.GameConfig;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Manages all docked and free-floating {@link MiniWindow} instances with Z-order sorting,
 * automatic vertical dock reflow, and top-to-bottom mouse event dispatch.
 */
public final class UiWindowManager {

    public static final int SIDEBAR_X = 1036;
    public static final int SIDEBAR_W = GameConfig.SCREEN_WIDTH - SIDEBAR_X;
    public static final int DOCK_SNAP_THRESHOLD_X = SIDEBAR_X - 40;
    private static final int DOCK_PADDING_X = 8;
    private static final int DOCK_PADDING_Y = 8;
    private static final int DOCK_GAP_Y = 8;

    private final List<MiniWindow> windows = new ArrayList<>();
    private MiniWindow activelyDraggedWindow = null;

    public void addWindow(MiniWindow window) {
        if (window == null) {
            return;
        }
        removeWindow(window.id());
        windows.add(window);
        layoutDockedWindows();
    }

    public void removeWindow(String id) {
        windows.removeIf(w -> w.id().equals(id));
        layoutDockedWindows();
    }

    public MiniWindow findById(String id) {
        for (MiniWindow w : windows) {
            if (w.id().equals(id)) {
                return w;
            }
        }
        return null;
    }

    public List<MiniWindow> allWindows() {
        return Collections.unmodifiableList(windows);
    }

    public void clear() {
        windows.clear();
        activelyDraggedWindow = null;
    }

    public boolean isDraggingAnyWindow() {
        return activelyDraggedWindow != null;
    }

    /**
     * Automatically stacks all visible docked windows cleanly down the right sidebar.
     */
    public void layoutDockedWindows() {
        int curY = DOCK_PADDING_Y;
        for (MiniWindow w : windows) {
            if (!w.isVisible() || !w.isDocked()) {
                continue;
            }
            w.setPosition(SIDEBAR_X + DOCK_PADDING_X, curY);
            curY += w.currentHeight() + DOCK_GAP_Y;
        }
    }

    public void bringToFront(MiniWindow window) {
        if (windows.remove(window)) {
            windows.add(window);
        }
    }

    public void render(Graphics2D g, UiContext ctx) {
        // Subtle docked sidebar background rail
        g.setColor(new Color(12, 15, 23, 215));
        g.fillRect(SIDEBAR_X, 0, SIDEBAR_W, GameConfig.SCREEN_HEIGHT);
        g.setColor(new Color(196, 162, 92, 140));
        g.drawLine(SIDEBAR_X, 0, SIDEBAR_X, GameConfig.SCREEN_HEIGHT);

        // Render docked windows first, then floating windows on top in Z-order
        for (MiniWindow w : windows) {
            if (w.isVisible() && w.isDocked()) {
                w.render(g, ctx);
            }
        }
        for (MiniWindow w : windows) {
            if (w.isVisible() && !w.isDocked()) {
                w.render(g, ctx);
            }
        }
    }

    /**
     * Dispatches left-mouse press top-to-bottom; returns true if any window consumed the click.
     */
    public boolean handleLeftPress(int px, int py, UiContext ctx) {
        // Check floating windows first (highest Z-order first), then docked windows
        for (int pass = 0; pass < 2; pass++) {
            boolean wantFloating = (pass == 0);
            for (int i = windows.size() - 1; i >= 0; i--) {
                MiniWindow w = windows.get(i);
                if (!w.isVisible() || (w.isDocked() == wantFloating)) {
                    continue;
                }
                if (w.contains(px, py)) {
                    if (!w.isDocked()) {
                        bringToFront(w);
                    }
                    boolean handled = w.handleLeftPress(px, py, ctx);
                    if (w.isDraggingWindow()) {
                        activelyDraggedWindow = w;
                        bringToFront(w);
                    }
                    return handled;
                }
            }
        }
        return false;
    }

    public boolean handleRightPress(int px, int py, UiContext ctx) {
        for (int pass = 0; pass < 2; pass++) {
            boolean wantFloating = (pass == 0);
            for (int i = windows.size() - 1; i >= 0; i--) {
                MiniWindow w = windows.get(i);
                if (!w.isVisible() || (w.isDocked() == wantFloating)) {
                    continue;
                }
                if (w.contains(px, py)) {
                    return w.handleRightPress(px, py, ctx);
                }
            }
        }
        return false;
    }

    public void updateDragging(int mx, int my) {
        if (activelyDraggedWindow != null) {
            activelyDraggedWindow.updateWindowDrag(mx, my);
        }
    }

    /**
     * Ends window dragging if active; returns true if a window drag was finished.
     */
    public boolean endWindowDrag() {
        if (activelyDraggedWindow != null) {
            activelyDraggedWindow.endWindowDrag(this);
            activelyDraggedWindow = null;
            return true;
        }
        return false;
    }

    /**
     * Delivers an item drop to the topmost window under {@code (px, py)}.
     */
    public boolean handleItemDrop(int px, int py, UiContext ctx) {
        for (int pass = 0; pass < 2; pass++) {
            boolean wantFloating = (pass == 0);
            for (int i = windows.size() - 1; i >= 0; i--) {
                MiniWindow w = windows.get(i);
                if (!w.isVisible() || w.isCollapsed() || (w.isDocked() == wantFloating)) {
                    continue;
                }
                if (w.contains(px, py)) {
                    return w.onItemDrop(px, py, w.contentRect(), ctx);
                }
            }
        }
        return false;
    }

    public boolean isPointOverAnyWindow(int px, int py) {
        for (MiniWindow w : windows) {
            if (w.contains(px, py)) {
                return true;
            }
        }
        return false;
    }
}
