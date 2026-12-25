package com.javar.ui;

import com.javar.items.ItemInstance;
import com.javar.items.ItemRegistry;
import com.javar.ui.windows.ContainerWindow;
import com.javar.ui.windows.EquipmentWindow;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.Rectangle;

import static org.junit.jupiter.api.Assertions.*;

class UiWindowManagerTest {

    private static final class DummyWindow extends MiniWindow {
        DummyWindow(String id, int height) {
            super(id, id, DEFAULT_WIDTH, height, true);
        }

        @Override
        protected void renderContent(Graphics2D g, Rectangle content, UiContext ctx) {
        }
    }

    @Test
    void dockedWindowsStackVerticallyAndReflowOnCollapse() {
        UiWindowManager manager = new UiWindowManager();
        DummyWindow w1 = new DummyWindow("w1", 200);
        DummyWindow w2 = new DummyWindow("w2", 150);

        manager.addWindow(w1);
        manager.addWindow(w2);

        assertEquals(UiWindowManager.SIDEBAR_X + 8, w1.x());
        assertEquals(8, w1.y());
        assertEquals(8 + 200 + 8, w2.y());

        w1.setCollapsed(true);
        manager.layoutDockedWindows();
        assertEquals(8 + MiniWindow.TITLE_BAR_HEIGHT + 8, w2.y(), "Second docked window should slide up on collapse");
    }

    @Test
    void draggingTitlebarUndocksAndSnapsBackToSidebar() {
        UiWindowManager manager = new UiWindowManager();
        UiContext ctx = new UiContext(null, null, null, null, null, null, null, manager);
        DummyWindow w1 = new DummyWindow("w1", 180);
        manager.addWindow(w1);
        assertTrue(w1.isDocked());

        // Press titlebar and drag out to center of screen
        assertTrue(manager.handleLeftPress(w1.x() + 20, w1.y() + 10, ctx));
        assertTrue(manager.isDraggingAnyWindow());
        manager.updateDragging(300, 250);
        assertTrue(manager.endWindowDrag());
        assertFalse(w1.isDocked(), "Window dragged to center should undock as floating");
        assertTrue(w1.x() < 400);

        // Drag back into right sidebar dock zone -> should snap back
        assertTrue(manager.handleLeftPress(w1.x() + 20, w1.y() + 10, ctx));
        manager.updateDragging(UiWindowManager.SIDEBAR_X + 40, 120);
        manager.endWindowDrag();
        assertTrue(w1.isDocked(), "Window dragged into sidebar should snap back to docked stack");
        assertEquals(UiWindowManager.SIDEBAR_X + 8, w1.x());
    }

    @Test
    void multipleContainerWindowsCanCoexistSimultaneously() {
        UiWindowManager manager = new UiWindowManager();
        ItemInstance pack = new ItemInstance(ItemRegistry.get("traveler_pack"));
        ItemInstance pouch = new ItemInstance(ItemRegistry.get("leather_pouch"));

        manager.addWindow(new EquipmentWindow());
        manager.addWindow(new ContainerWindow(pack));
        manager.addWindow(new ContainerWindow(pouch));

        assertEquals(3, manager.allWindows().size());
        assertNotNull(manager.findById(ContainerWindow.windowIdFor(pack)));
        assertNotNull(manager.findById(ContainerWindow.windowIdFor(pouch)));
    }
}
