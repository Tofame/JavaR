package com.javar.components;

import com.javar.items.ItemInstance;

import java.util.ArrayList;
import java.util.List;

/**
 * Backpack inventory holding item stacks and gold.
 */
public final class Inventory {

    public final List<ItemInstance> items = new ArrayList<>();
    public int capacity;
    public int gold;

    public Inventory(int capacity, int startingGold) {
        this.capacity = capacity;
        this.gold = startingGold;
    }

    public boolean addItem(ItemInstance incoming) {
        if (incoming == null) {
            return false;
        }
        if (incoming.definition().stackable()) {
            for (ItemInstance existing : items) {
                if (existing.definition().id().equals(incoming.definition().id())) {
                    existing.addQuantity(incoming.quantity());
                    return true;
                }
            }
        }
        if (items.size() >= capacity) {
            return false;
        }
        items.add(incoming);
        return true;
    }

    public ItemInstance removeAt(int index) {
        if (index < 0 || index >= items.size()) {
            return null;
        }
        return items.remove(index);
    }

    public ItemInstance findById(String itemId) {
        for (ItemInstance item : items) {
            if (item.definition().id().equals(itemId)) {
                return item;
            }
        }
        return null;
    }

    public boolean consumeOne(ItemInstance item) {
        if (item == null || item.quantity() <= 0) {
            return false;
        }
        item.addQuantity(-1);
        if (item.quantity() <= 0) {
            items.remove(item);
        }
        return true;
    }
}
