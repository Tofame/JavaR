package com.javar.items;

import com.javar.appearance.TibiaColorPalette;

/**
 * Concrete item stack in an inventory or equipped slot, with optional custom dye color.
 */
public final class ItemInstance {

    private final ItemDefinition definition;
    private int quantity;
    private int dyeColorIndex;

    public ItemInstance(ItemDefinition definition, int quantity, int dyeColorIndex) {
        this.definition = definition;
        this.quantity = Math.max(1, quantity);
        this.dyeColorIndex = dyeColorIndex;
    }

    public ItemInstance(ItemDefinition definition) {
        this(definition, 1, TibiaColorPalette.ORIGINAL);
    }

    public ItemInstance(ItemDefinition definition, int quantity) {
        this(definition, quantity, TibiaColorPalette.ORIGINAL);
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
}
