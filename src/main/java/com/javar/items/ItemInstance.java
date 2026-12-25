package com.javar.items;

import com.javar.appearance.OutfitColorPalette;

/**
 * Concrete item stack in an equipment slot, backpack container, or on the ground.
 * Backpacks/pouches carry an internal fixed-size {@code containerSlots} array supporting nested bags.
 */
public final class ItemInstance {

    private final ItemDefinition definition;
    private int quantity;
    private int dyeColorIndex;
    private final ItemInstance[] containerSlots;

    public ItemInstance(ItemDefinition definition, int quantity, int dyeColorIndex, int containerCapacity) {
        this.definition = definition;
        this.quantity = Math.max(1, quantity);
        this.dyeColorIndex = dyeColorIndex;
        this.containerSlots = containerCapacity > 0 ? new ItemInstance[containerCapacity] : null;
    }

    public ItemInstance(ItemDefinition definition, int quantity, int dyeColorIndex) {
        this(definition, quantity, dyeColorIndex, defaultContainerCapacity(definition));
    }

    public ItemInstance(ItemDefinition definition) {
        this(definition, 1, OutfitColorPalette.ORIGINAL);
    }

    public ItemInstance(ItemDefinition definition, int quantity) {
        this(definition, quantity, OutfitColorPalette.ORIGINAL);
    }

    private static int defaultContainerCapacity(ItemDefinition def) {
        if (def == null) {
            return 0;
        }
        return switch (def.id()) {
            case "traveler_pack" -> 12;
            case "leather_pouch" -> 8;
            default -> 0;
        };
    }

    public ItemDefinition definition() {
        return definition;
    }

    public int quantity() {
        return quantity;
    }

    public void addQuantity(int delta) {
        this.quantity = Math.max(0, this.quantity + delta);
    }

    public int dyeColorIndex() {
        return dyeColorIndex;
    }

    public void setDyeColorIndex(int dyeColorIndex) {
        this.dyeColorIndex = dyeColorIndex;
    }

    public boolean isContainer() {
        return containerSlots != null;
    }

    public int containerCapacity() {
        return containerSlots == null ? 0 : containerSlots.length;
    }

    public ItemInstance slotAt(int index) {
        if (containerSlots == null || index < 0 || index >= containerSlots.length) {
            return null;
        }
        return containerSlots[index];
    }

    public void setSlot(int index, ItemInstance item) {
        if (containerSlots != null && index >= 0 && index < containerSlots.length) {
            containerSlots[index] = item;
        }
    }

    public boolean addToContainer(ItemInstance incoming) {
        if (containerSlots == null || incoming == null || incoming == this) {
            return false;
        }
        if (incoming.definition().stackable()) {
            for (ItemInstance existing : containerSlots) {
                if (existing != null && existing.definition().id().equals(incoming.definition().id())) {
                    existing.addQuantity(incoming.quantity());
                    return true;
                }
            }
        }
        for (int i = 0; i < containerSlots.length; i++) {
            if (containerSlots[i] == null) {
                containerSlots[i] = incoming;
                return true;
            }
        }
        // Try nested backpacks if top container is full
        for (ItemInstance existing : containerSlots) {
            if (existing != null && existing.isContainer() && existing.addToContainer(incoming)) {
                return true;
            }
        }
        return false;
    }

    public int countRecursive(String itemId) {
        if (containerSlots == null) {
            return 0;
        }
        int total = 0;
        for (ItemInstance slot : containerSlots) {
            if (slot == null) {
                continue;
            }
            if (slot.definition().id().equals(itemId)) {
                total += slot.quantity();
            }
            if (slot.isContainer()) {
                total += slot.countRecursive(itemId);
            }
        }
        return total;
    }

    public boolean consumeOneRecursive(String itemId) {
        if (containerSlots == null) {
            return false;
        }
        for (int i = 0; i < containerSlots.length; i++) {
            ItemInstance slot = containerSlots[i];
            if (slot == null) {
                continue;
            }
            if (slot.definition().id().equals(itemId) && slot.quantity() > 0) {
                slot.addQuantity(-1);
                if (slot.quantity() <= 0) {
                    containerSlots[i] = null;
                }
                return true;
            }
            if (slot.isContainer() && slot.consumeOneRecursive(itemId)) {
                return true;
            }
        }
        return false;
    }
}
