package com.javar.ui;

import com.javar.engine.GameConfig;
import com.javar.render.UiStyle;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Reusable, draggable, collapsible, closable, and sidebar-dockable RPG mini-window.
 *
 * <p>To add a new UI panel to the game, simply subclass {@code MiniWindow} and override
 * {@link #renderContent(Graphics2D, Rectangle, UiContext)} and optional mouse hooks.
 * Titlebar dragging, dock snapping, collapse/expand, close, and Z-ordering are handled automatically.
 */
public abstract class MiniWindow {

    public static final int TITLE_BAR_HEIGHT = 26;
    public static final int DEFAULT_WIDTH = 228;

    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 12);
    private static final Font BTN_FONT = new Font("SansSerif", Font.BOLD, 12);

    private final String id;
    private String title;
    private final boolean closable;

    protected int x;
    protected int y;
    protected int width;
    protected int expandedHeight;

    private boolean visible = true;
    private boolean collapsed = false;
    private boolean docked = true;

    private boolean draggingWindow = false;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;

    protected MiniWindow(String id, String title, int width, int expandedHeight, boolean closable) {
        this.id = id;
        this.title = title;
        this.width = width;
        this.expandedHeight = expandedHeight;
        this.closable = closable;
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public boolean isClosable() {
        return closable;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    public void setCollapsed(boolean collapsed) {
        this.collapsed = collapsed;
    }

    public boolean isDocked() {
        return docked;
    }

    public void setDocked(boolean docked) {
        this.docked = docked;
    }

    public boolean isDraggingWindow() {
        return draggingWindow;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int width() {
        return width;
    }

    public int currentHeight() {
        return collapsed ? TITLE_BAR_HEIGHT : expandedHeight;
    }

    public void setPosition(int x, int y) {
        this.x = Math.max(4, Math.min(GameConfig.SCREEN_WIDTH - width - 4, x));
        this.y = Math.max(4, Math.min(GameConfig.SCREEN_HEIGHT - TITLE_BAR_HEIGHT - 4, y));
    }

    public Rectangle bounds() {
        return new Rectangle(x, y, width, currentHeight());
    }

    public Rectangle titleBarRect() {
        return new Rectangle(x, y, width, TITLE_BAR_HEIGHT);
    }

    public Rectangle contentRect() {
        return new Rectangle(x + 6, y + TITLE_BAR_HEIGHT + 4, width - 12, Math.max(0, expandedHeight - TITLE_BAR_HEIGHT - 10));
    }

    private Rectangle collapseButtonRect() {
        int bx = closable ? (x + width - 46) : (x + width - 24);
        return new Rectangle(bx, y + 4, 18, 18);
    }

    private Rectangle closeButtonRect() {
        return new Rectangle(x + width - 24, y + 4, 18, 18);
    }

    public boolean contains(int px, int py) {
        return visible && bounds().contains(px, py);
    }

    public final void render(Graphics2D g, UiContext ctx) {
        if (!visible) {
            return;
        }
        int h = currentHeight();
        int mx = ctx.mouseX();
        int my = ctx.mouseY();

        // Outer window frame
        g.setColor(new Color(16, 19, 28, 236));
        g.fillRoundRect(x, y, width, h, 10, 10);

        // Titlebar strip
        g.setColor(draggingWindow ? new Color(48, 56, 78, 245) : new Color(26, 31, 46, 245));
        g.fillRoundRect(x + 1, y + 1, width - 2, TITLE_BAR_HEIGHT - 1, 9, 9);
        if (!collapsed) {
            g.setColor(UiStyle.BORDER_MUTED);
            g.drawLine(x + 2, y + TITLE_BAR_HEIGHT, x + width - 2, y + TITLE_BAR_HEIGHT);
        }

        // Border
        g.setColor(draggingWindow ? UiStyle.ACCENT_GOLD : UiStyle.BORDER_GOLD);
        g.drawRoundRect(x, y, width, h, 10, 10);

        // Title text
        g.setFont(TITLE_FONT);
        UiStyle.drawShadowText(g, title, x + 10, y + 17, UiStyle.ACCENT_GOLD);

        // Collapse button (- / +)
        Rectangle colBtn = collapseButtonRect();
        g.setColor(colBtn.contains(mx, my) ? new Color(245, 205, 95, 75) : new Color(36, 42, 60, 220));
        g.fillRoundRect(colBtn.x, colBtn.y, colBtn.width, colBtn.height, 4, 4);
        g.setFont(BTN_FONT);
        UiStyle.drawShadowText(g, collapsed ? "+" : "–", colBtn.x + 5, colBtn.y + 13, UiStyle.TEXT_PRIMARY);

        // Close button (x)
        if (closable) {
            Rectangle clsBtn = closeButtonRect();
            g.setColor(clsBtn.contains(mx, my) ? new Color(215, 60, 60, 190) : new Color(36, 42, 60, 220));
            g.fillRoundRect(clsBtn.x, clsBtn.y, clsBtn.width, clsBtn.height, 4, 4);
            UiStyle.drawShadowText(g, "×", clsBtn.x + 5, clsBtn.y + 13, Color.WHITE);
        }

        if (!collapsed) {
            renderContent(g, contentRect(), ctx);
        }
    }

    /**
     * Handles titlebar buttons and dragging; delegates content clicks to subclasses.
     */
    public final boolean handleLeftPress(int px, int py, UiContext ctx) {
        if (!contains(px, py)) {
            return false;
        }
        if (collapseButtonRect().contains(px, py)) {
            collapsed = !collapsed;
            ctx.windows.layoutDockedWindows();
            return true;
        }
        if (closable && closeButtonRect().contains(px, py)) {
            visible = false;
            onClosed(ctx);
            ctx.windows.layoutDockedWindows();
            return true;
        }
        if (titleBarRect().contains(px, py)) {
            draggingWindow = true;
            dragOffsetX = px - x;
            dragOffsetY = py - y;
            return true;
        }
        if (!collapsed) {
            return onContentLeftPress(px, py, contentRect(), ctx);
        }
        return true;
    }

    public final boolean handleRightPress(int px, int py, UiContext ctx) {
        if (!contains(px, py) || collapsed || titleBarRect().contains(px, py)) {
            return contains(px, py);
        }
        return onContentRightPress(px, py, contentRect(), ctx);
    }

    public final void updateWindowDrag(int mx, int my) {
        if (!draggingWindow) {
            return;
        }
        setPosition(mx - dragOffsetX, my - dragOffsetY);
    }

    public final void endWindowDrag(UiWindowManager manager) {
        if (!draggingWindow) {
            return;
        }
        draggingWindow = false;
        // Snap back into right dock if dragged into the right sidebar zone; otherwise float freely!
        boolean inDockZone = (x + width / 2) >= UiWindowManager.DOCK_SNAP_THRESHOLD_X;
        this.docked = inDockZone;
        if (inDockZone) {
            manager.layoutDockedWindows();
        }
    }

    /**
     * Called when an item/payload drag is released over this window's content area.
     */
    public boolean onItemDrop(int px, int py, Rectangle content, UiContext ctx) {
        return false;
    }

    protected void onClosed(UiContext ctx) {
    }

    protected abstract void renderContent(Graphics2D g, Rectangle content, UiContext ctx);

    protected boolean onContentLeftPress(int px, int py, Rectangle content, UiContext ctx) {
        return true;
    }

    protected boolean onContentRightPress(int px, int py, Rectangle content, UiContext ctx) {
        return true;
    }
}
