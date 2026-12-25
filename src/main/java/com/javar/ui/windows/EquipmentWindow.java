package com.javar.ui.windows;

import com.javar.appearance.OutfitColorPalette;
import com.javar.components.Equipment;
import com.javar.engine.DragState;
import com.javar.engine.SoundId;
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemInstance;
import com.javar.systems.EntitySpawners;
import com.javar.ui.MiniWindow;
import com.javar.ui.SlotRenderer;
import com.javar.ui.UiContext;

import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Draggable, dockable 3x4 Equipment Doll mini-window supporting drag-and-drop equipping,
 * right-click dyeing, and opening the equipped Backpack container.
 */
public final class EquipmentWindow extends MiniWindow {

    private static final int SLOT_SIZE = 56;
    private static final int SLOT_GAP = 8;

    private static final EquipmentSlot[][] GRID = {
            {EquipmentSlot.NECKLACE, EquipmentSlot.HEAD, EquipmentSlot.BACK},
            {EquipmentSlot.LEFT_HAND, EquipmentSlot.BODY, EquipmentSlot.RIGHT_HAND},
            {EquipmentSlot.RING, EquipmentSlot.LEGS, EquipmentSlot.AMMO},
            {null, EquipmentSlot.FEET, null}
    };

    public EquipmentWindow() {
        super("equipment", "Equipment", DEFAULT_WIDTH, 290, false);
    }

    @Override
    protected void renderContent(Graphics2D g, Rectangle content, UiContext ctx) {
        Equipment equip = getPlayerEquipment(ctx);
        if (equip == null) {
            return;
        }
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        for (int r = 0; r < GRID.length; r++) {
            for (int c = 0; c < GRID[r].length; c++) {
                EquipmentSlot slot = GRID[r][c];
                if (slot == null) {
                    continue;
                }
                Rectangle rect = slotRect(content, r, c);
                ItemInstance item = equip.get(slot);
                boolean hovered = rect.contains(mx, my);
                if (hovered && item != null) {
                    ctx.setHoveredItem(item);
                }
                SlotRenderer.drawSlot(g, ctx.assets, rect, item, slot.displayName(), hovered);
            }
        }
    }

    @Override
    protected boolean onContentLeftPress(int px, int py, Rectangle content, UiContext ctx) {
        Equipment equip = getPlayerEquipment(ctx);
        if (equip == null) {
            return true;
        }
        EquipmentSlot hit = findSlotAt(content, px, py);
        if (hit != null) {
            ItemInstance worn = equip.get(hit);
            if (worn != null) {
                ctx.session.drag.beginEquip(hit, worn, px, py);
            }
        }
        return true;
    }

    @Override
    protected boolean onContentRightPress(int px, int py, Rectangle content, UiContext ctx) {
        Equipment equip = getPlayerEquipment(ctx);
        if (equip == null) {
            return true;
        }
        EquipmentSlot hit = findSlotAt(content, px, py);
        if (hit == null) {
            return true;
        }
        ItemInstance worn = equip.get(hit);
        if (worn == null) {
            return true;
        }
        if (hit == EquipmentSlot.BACK && worn.isContainer()) {
            openContainerWindow(worn, ctx);
        } else {
            int nextDye = worn.dyeColorIndex() == OutfitColorPalette.ORIGINAL
                    ? 0
                    : OutfitColorPalette.wrapPaletteIndex(worn.dyeColorIndex() + 7);
            worn.setDyeColorIndex(nextDye);
            EntitySpawners.syncEquipment(ctx.world, ctx.session.playerEntityId);
            ctx.audio.playSfx(SoundId.SFX_POWERUP);
        }
        return true;
    }

    @Override
    public boolean onItemDrop(int px, int py, Rectangle content, UiContext ctx) {
        DragState drag = ctx.session.drag;
        if (drag.item == null) {
            return false;
        }
        Equipment equip = getPlayerEquipment(ctx);
        if (equip == null) {
            return false;
        }
        EquipmentSlot targetSlot = findSlotAt(content, px, py);
        if (targetSlot == null) {
            return false;
        }
        if (drag.item.definition().slot() != targetSlot) {
            ctx.audio.playSfx(SoundId.SFX_BLOCKED);
            return true;
        }
        if (drag.source == DragState.Source.EQUIP_SLOT && drag.equipSlot == targetSlot) {
            return true;
        }

        ItemInstance displaced = equip.equip(drag.item);
        ContainerWindow.finishDragSourceTransfer(drag, displaced, ctx);
        EntitySpawners.syncEquipment(ctx.world, ctx.session.playerEntityId);
        ctx.audio.playSfx(SoundId.SFX_UNLOCK);
        return true;
    }

    public static void openContainerWindow(ItemInstance container, UiContext ctx) {
        if (container == null || !container.isContainer()) {
            return;
        }
        String winId = ContainerWindow.windowIdFor(container);
        MiniWindow existing = ctx.windows.findById(winId);
        if (existing != null) {
            existing.setVisible(true);
            existing.setCollapsed(false);
            ctx.windows.bringToFront(existing);
            ctx.windows.layoutDockedWindows();
        } else {
            ContainerWindow cw = new ContainerWindow(container);
            ctx.windows.addWindow(cw);
        }
        ctx.audio.playSfx(SoundId.SFX_CURSOR);
    }

    private Equipment getPlayerEquipment(UiContext ctx) {
        int pid = ctx.session.playerEntityId;
        return ctx.world.isAlive(pid) ? ctx.world.get(pid, Equipment.class) : null;
    }

    private static Rectangle slotRect(Rectangle content, int row, int col) {
        int totalW = 3 * SLOT_SIZE + 2 * SLOT_GAP;
        int startX = content.x + (content.width - totalW) / 2;
        int startY = content.y + 4;
        return new Rectangle(startX + col * (SLOT_SIZE + SLOT_GAP), startY + row * (SLOT_SIZE + SLOT_GAP), SLOT_SIZE, SLOT_SIZE);
    }

    private static EquipmentSlot findSlotAt(Rectangle content, int px, int py) {
        for (int r = 0; r < GRID.length; r++) {
            for (int c = 0; c < GRID[r].length; c++) {
                EquipmentSlot slot = GRID[r][c];
                if (slot != null && slotRect(content, r, c).contains(px, py)) {
                    return slot;
                }
            }
        }
        return null;
    }
}
