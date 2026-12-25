package com.javar.ui.windows;

import com.javar.components.Equipment;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.engine.DragState;
import com.javar.engine.SoundId;
import com.javar.items.ItemInstance;
import com.javar.systems.EntitySpawners;
import com.javar.ui.MiniWindow;
import com.javar.ui.SlotRenderer;
import com.javar.ui.UiContext;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Reusable draggable/dockable window representing any open {@link ItemInstance} container
 * (backpacks, nested pouches, etc.). Multiple containers can stay open simultaneously.
 */
public final class ContainerWindow extends MiniWindow {

    private static final int COLS = 4;
    private static final int CELL_SIZE = 48;
    private static final int CELL_GAP = 6;

    private final ItemInstance container;

    public ContainerWindow(ItemInstance container) {
        super(
                windowIdFor(container),
                container.definition().name(),
                DEFAULT_WIDTH,
                computeHeight(container.containerCapacity()),
                true
        );
        this.container = container;
    }

    public static String windowIdFor(ItemInstance container) {
        return "container_" + System.identityHashCode(container);
    }

    public ItemInstance container() {
        return container;
    }

    private static int computeHeight(int capacity) {
        int rows = Math.max(1, (int) Math.ceil(capacity / (double) COLS));
        return TITLE_BAR_HEIGHT + 16 + rows * CELL_SIZE + (rows - 1) * CELL_GAP;
    }

    @Override
    protected void renderContent(Graphics2D g, Rectangle content, UiContext ctx) {
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        int cap = container.containerCapacity();
        for (int i = 0; i < cap; i++) {
            Rectangle cell = cellRect(content, i);
            ItemInstance item = container.slotAt(i);
            boolean hovered = cell.contains(mx, my);
            if (hovered && item != null) {
                ctx.setHoveredItem(item);
            }
            SlotRenderer.drawSlot(g, ctx.assets, cell, item, "", hovered);
        }
    }

    @Override
    protected boolean onContentLeftPress(int px, int py, Rectangle content, UiContext ctx) {
        int idx = findCellAt(content, px, py);
        if (idx >= 0) {
            ItemInstance item = container.slotAt(idx);
            if (item != null) {
                ctx.session.drag.beginBag(container, idx, item, px, py);
            }
        }
        return true;
    }

    @Override
    protected boolean onContentRightPress(int px, int py, Rectangle content, UiContext ctx) {
        int idx = findCellAt(content, px, py);
        if (idx < 0) {
            return true;
        }
        ItemInstance item = container.slotAt(idx);
        if (item == null) {
            return true;
        }

        int playerId = ctx.session.playerEntityId;
        if (item.isContainer()) {
            EquipmentWindow.openContainerWindow(item, ctx);
        } else if (item.definition().isConsumable()) {
            Stats stats = ctx.world.get(playerId, Stats.class);
            Transform tr = ctx.world.get(playerId, Transform.class);
            if (stats != null) {
                int healed = stats.heal(item.definition().healAmount());
                int mana = stats.restoreMana(item.definition().manaRestore());
                if (healed > 0 || mana > 0) {
                    item.addQuantity(-1);
                    if (item.quantity() <= 0) {
                        container.setSlot(idx, null);
                    }
                    if (tr != null) {
                        if (healed > 0) EntitySpawners.spawnFloatingText(ctx.world, "+" + healed + " HP", new Color(80, 235, 110), tr.x + 20, tr.y);
                        if (mana > 0) EntitySpawners.spawnFloatingText(ctx.world, "+" + mana + " MP", new Color(90, 165, 255), tr.x + 20, tr.y - 16);
                    }
                    ctx.audio.playSfx(SoundId.SFX_POWERUP);
                }
            }
        } else if (item.definition().isEquippable()) {
            Equipment equip = ctx.world.get(playerId, Equipment.class);
            if (equip != null) {
                ItemInstance prev = equip.equip(item);
                container.setSlot(idx, prev);
                EntitySpawners.syncEquipment(ctx.world, playerId);
                ctx.audio.playSfx(SoundId.SFX_UNLOCK);
            }
        }
        return true;
    }

    @Override
    public boolean onItemDrop(int px, int py, Rectangle content, UiContext ctx) {
        DragState drag = ctx.session.drag;
        if (drag.item == null || drag.item == container) {
            return false;
        }
        int targetIdx = findCellAt(content, px, py);
        if (targetIdx < 0) {
            // Dropped anywhere inside the container panel -> add to first free slot!
            if (container.addToContainer(drag.item)) {
                finishDragSourceTransfer(drag, null, ctx);
                EntitySpawners.syncEquipment(ctx.world, ctx.session.playerEntityId);
                ctx.audio.playSfx(SoundId.SFX_CURSOR);
                return true;
            }
            return false;
        }

        if (drag.source == DragState.Source.BAG_SLOT && drag.sourceContainer == container && drag.slotIndex == targetIdx) {
            return true;
        }

        ItemInstance existing = container.slotAt(targetIdx);
        // Dropping onto a nested bag puts item inside it
        if (existing != null && existing.isContainer() && existing != drag.item) {
            if (existing.addToContainer(drag.item)) {
                finishDragSourceTransfer(drag, null, ctx);
                EntitySpawners.syncEquipment(ctx.world, ctx.session.playerEntityId);
                ctx.audio.playSfx(SoundId.SFX_CURSOR);
            }
            return true;
        }

        // Merge identical stackables
        if (existing != null
                && existing.definition().stackable()
                && existing.definition().id().equals(drag.item.definition().id())) {
            existing.addQuantity(drag.item.quantity());
            finishDragSourceTransfer(drag, null, ctx);
            EntitySpawners.syncEquipment(ctx.world, ctx.session.playerEntityId);
            ctx.audio.playSfx(SoundId.SFX_CURSOR);
            return true;
        }

        // Swap or place
        container.setSlot(targetIdx, drag.item);
        finishDragSourceTransfer(drag, existing, ctx);
        EntitySpawners.syncEquipment(ctx.world, ctx.session.playerEntityId);
        ctx.audio.playSfx(SoundId.SFX_CURSOR);
        return true;
    }

    @Override
    protected void onClosed(UiContext ctx) {
        ctx.windows.removeWindow(id());
    }

    public static void finishDragSourceTransfer(DragState drag, ItemInstance displaced, UiContext ctx) {
        int playerId = ctx.session.playerEntityId;
        switch (drag.source) {
            case BAG_SLOT -> {
                if (drag.sourceContainer != null) {
                    drag.sourceContainer.setSlot(drag.slotIndex, displaced);
                }
            }
            case EQUIP_SLOT -> {
                Equipment equip = ctx.world.get(playerId, Equipment.class);
                if (equip != null && drag.equipSlot != null) {
                    equip.unequip(drag.equipSlot);
                    if (displaced != null) {
                        if (displaced.definition().slot() == drag.equipSlot) {
                            equip.equip(displaced);
                        } else {
                            EntitySpawners.givePlayerItem(ctx.world, playerId, displaced);
                        }
                    }
                }
            }
            case GROUND_ITEM -> {
                if (ctx.world.isAlive(drag.groundEntityId)) {
                    ctx.world.destroyEntity(drag.groundEntityId);
                }
                if (displaced != null) {
                    EntitySpawners.givePlayerItem(ctx.world, playerId, displaced);
                }
            }
            default -> {
            }
        }
    }

    private Rectangle cellRect(Rectangle content, int idx) {
        int row = idx / COLS;
        int col = idx % COLS;
        int gridW = COLS * CELL_SIZE + (COLS - 1) * CELL_GAP;
        int startX = content.x + (content.width - gridW) / 2;
        int startY = content.y + 4;
        return new Rectangle(startX + col * (CELL_SIZE + CELL_GAP), startY + row * (CELL_SIZE + CELL_GAP), CELL_SIZE, CELL_SIZE);
    }

    private int findCellAt(Rectangle content, int px, int py) {
        int cap = container.containerCapacity();
        for (int i = 0; i < cap; i++) {
            if (cellRect(content, i).contains(px, py)) {
                return i;
            }
        }
        return -1;
    }
}
