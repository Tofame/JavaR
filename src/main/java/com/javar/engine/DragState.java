package com.javar.engine;

import com.javar.ecs.EntityId;
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemInstance;

/**
 * Active mouse drag-and-drop payload spanning Equipment Doll slots, Backpack containers,
 * Action Bar slots, and Ground Items on the map.
 */
public final class DragState {

    public enum Source {
        NONE,
        EQUIP_SLOT,
        BAG_SLOT,
        ACTION_BAR,
        GROUND_ITEM
    }

    public Source source = Source.NONE;
    public EquipmentSlot equipSlot = null;
    public ItemInstance sourceContainer = null;
    public int slotIndex = -1;
    public int groundEntityId = EntityId.INVALID;
    public ItemInstance item = null;
    public int startX = 0;
    public int startY = 0;
    public boolean dragging = false;

    public void beginEquip(EquipmentSlot slot, ItemInstance item, int sx, int sy) {
        clear();
        this.source = Source.EQUIP_SLOT;
        this.equipSlot = slot;
        this.item = item;
        this.startX = sx;
        this.startY = sy;
    }

    public void beginBag(ItemInstance container, int bagSlotIndex, ItemInstance item, int sx, int sy) {
        clear();
        this.source = Source.BAG_SLOT;
        this.sourceContainer = container;
        this.slotIndex = bagSlotIndex;
        this.item = item;
        this.startX = sx;
        this.startY = sy;
    }

    public void beginActionBar(int barIndex, int sx, int sy) {
        clear();
        this.source = Source.ACTION_BAR;
        this.slotIndex = barIndex;
        this.startX = sx;
        this.startY = sy;
    }

    public void beginGround(int entityId, ItemInstance item, int sx, int sy) {
        clear();
        this.source = Source.GROUND_ITEM;
        this.groundEntityId = entityId;
        this.item = item;
        this.startX = sx;
        this.startY = sy;
    }

    public void updateMouse(int mx, int my) {
        if (source != Source.NONE && !dragging) {
            if (Math.hypot(mx - startX, my - startY) >= 6.0) {
                dragging = true;
            }
        }
    }

    public boolean hasPayload() {
        return source != Source.NONE;
    }

    public void clear() {
        source = Source.NONE;
        equipSlot = null;
        sourceContainer = null;
        slotIndex = -1;
        groundEntityId = EntityId.INVALID;
        item = null;
        dragging = false;
    }
}
