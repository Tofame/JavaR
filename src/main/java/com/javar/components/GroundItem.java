package com.javar.components;

import com.javar.items.ItemInstance;

/**
 * Item resting on the ground map that can be picked up or dragged into a backpack/equipment slot.
 */
public final class GroundItem {

    public final ItemInstance item;

    public GroundItem(ItemInstance item) {
        this.item = item;
    }
}
