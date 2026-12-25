package com.javar.components;

import com.javar.items.EquipmentSlot;
import com.javar.items.ItemInstance;

import java.util.Collection;
import java.util.EnumMap;

/**
 * Equipped gear mapped by {@link EquipmentSlot}. Drives both stat bonuses and paperdoll layers.
 */
public final class Equipment {

    private final EnumMap<EquipmentSlot, ItemInstance> equipped = new EnumMap<>(EquipmentSlot.class);

    public ItemInstance equip(ItemInstance item) {
        if (item == null || !item.definition().isEquippable()) {
            return null;
        }
        return equipped.put(item.definition().slot(), item);
    }

    public ItemInstance unequip(EquipmentSlot slot) {
        return equipped.remove(slot);
    }

    public ItemInstance get(EquipmentSlot slot) {
        return equipped.get(slot);
    }

    public Collection<ItemInstance> all() {
        return equipped.values();
    }

    public EnumMap<EquipmentSlot, ItemInstance> slots() {
        return equipped;
    }
}
