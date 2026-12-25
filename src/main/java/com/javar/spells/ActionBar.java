package com.javar.spells;

import com.javar.components.CharacterClass;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Focused 6-slot spell & item action bar:
 * F1 = Heal, F2 & F3 = Class Signature Spells, F4 = HP Potion, F5 = Mana Crystal, F6 = Flex Slot.
 * Supports drag-and-drop slot swapping, dropping items from backpack, and arbitrary key rebinding.
 */
public final class ActionBar {

    public static final int SLOT_COUNT = 6;

    private static final List<ActionPreset> CYCLE_PRESETS = List.of(
            new ActionPreset(ActionBarSlot.Kind.SPELL, "light_heal"),
            new ActionPreset(ActionBarSlot.Kind.SPELL, "whirlwind"),
            new ActionPreset(ActionBarSlot.Kind.SPELL, "earthshatter"),
            new ActionPreset(ActionBarSlot.Kind.SPELL, "shadow_step"),
            new ActionPreset(ActionBarSlot.Kind.SPELL, "fan_of_knives"),
            new ActionPreset(ActionBarSlot.Kind.SPELL, "chain_lightning"),
            new ActionPreset(ActionBarSlot.Kind.SPELL, "meteor_storm"),
            new ActionPreset(ActionBarSlot.Kind.SPELL, "power_shot"),
            new ActionPreset(ActionBarSlot.Kind.SPELL, "arrow_volley"),
            new ActionPreset(ActionBarSlot.Kind.SPELL, "swift_haste"),
            new ActionPreset(ActionBarSlot.Kind.ITEM, "health_potion"),
            new ActionPreset(ActionBarSlot.Kind.ITEM, "mana_crystal")
    );

    private final ActionBarSlot[] slots = new ActionBarSlot[SLOT_COUNT];
    private final Map<String, Double> cooldowns = new HashMap<>();
    private int rebindingSlotIndex = -1;

    public ActionBar() {
        populateDefaults(CharacterClass.WARRIOR);
    }

    public void populateDefaults(CharacterClass cls) {
        cooldowns.clear();
        rebindingSlotIndex = -1;

        String sig1 = switch (cls) {
            case WARRIOR -> "whirlwind";
            case ROGUE -> "shadow_step";
            case SORCERER -> "chain_lightning";
            case BOWMAN -> "power_shot";
        };
        String sig2 = switch (cls) {
            case WARRIOR -> "earthshatter";
            case ROGUE -> "fan_of_knives";
            case SORCERER -> "meteor_storm";
            case BOWMAN -> "arrow_volley";
        };

        slots[0] = new ActionBarSlot(ActionBarSlot.Kind.SPELL, "light_heal", KeyEvent.VK_F1);
        slots[1] = new ActionBarSlot(ActionBarSlot.Kind.SPELL, sig1, KeyEvent.VK_F2);
        slots[2] = new ActionBarSlot(ActionBarSlot.Kind.SPELL, sig2, KeyEvent.VK_F3);
        slots[3] = new ActionBarSlot(ActionBarSlot.Kind.ITEM, "health_potion", KeyEvent.VK_F4);
        slots[4] = new ActionBarSlot(ActionBarSlot.Kind.ITEM, "mana_crystal", KeyEvent.VK_F5);
        slots[5] = new ActionBarSlot(ActionBarSlot.Kind.SPELL, "swift_haste", KeyEvent.VK_F6);
    }

    public ActionBarSlot slot(int index) {
        return slots[index];
    }

    public int slotCount() {
        return SLOT_COUNT;
    }

    public int rebindingSlotIndex() {
        return rebindingSlotIndex;
    }

    public boolean isRebinding() {
        return rebindingSlotIndex >= 0;
    }

    public void startRebinding(int slotIndex) {
        if (slotIndex >= 0 && slotIndex < SLOT_COUNT) {
            this.rebindingSlotIndex = slotIndex;
        }
    }

    public void cancelRebinding() {
        this.rebindingSlotIndex = -1;
    }

    public void bindKey(int slotIndex, int keyCode) {
        if (slotIndex < 0 || slotIndex >= SLOT_COUNT) {
            return;
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (i != slotIndex && slots[i].keyCode == keyCode) {
                slots[i].keyCode = -1;
            }
        }
        slots[slotIndex].keyCode = keyCode;
        rebindingSlotIndex = -1;
    }

    /**
     * Swaps the spell/item payloads between two action bar slots while keeping their keybinds in place.
     */
    public void swapSlotActions(int idxA, int idxB) {
        if (idxA < 0 || idxA >= SLOT_COUNT || idxB < 0 || idxB >= SLOT_COUNT || idxA == idxB) {
            return;
        }
        ActionBarSlot a = slots[idxA];
        ActionBarSlot b = slots[idxB];
        ActionBarSlot.Kind tmpKind = a.kind;
        String tmpId = a.actionId;
        a.kind = b.kind;
        a.actionId = b.actionId;
        b.kind = tmpKind;
        b.actionId = tmpId;
    }

    public void assignItem(int slotIndex, String itemId) {
        if (slotIndex >= 0 && slotIndex < SLOT_COUNT && itemId != null) {
            slots[slotIndex].kind = ActionBarSlot.Kind.ITEM;
            slots[slotIndex].actionId = itemId;
        }
    }

    public void cycleSlotAction(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= SLOT_COUNT) {
            return;
        }
        ActionBarSlot slot = slots[slotIndex];
        int currentIdx = -1;
        for (int i = 0; i < CYCLE_PRESETS.size(); i++) {
            ActionPreset p = CYCLE_PRESETS.get(i);
            if (p.kind == slot.kind && p.id.equals(slot.actionId)) {
                currentIdx = i;
                break;
            }
        }
        ActionPreset next = CYCLE_PRESETS.get((currentIdx + 1) % CYCLE_PRESETS.size());
        slot.kind = next.kind;
        slot.actionId = next.id;
    }

    public int findSlotByKey(int keyCode) {
        if (keyCode < 0) {
            return -1;
        }
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slots[i].keyCode == keyCode) {
                return i;
            }
        }
        return -1;
    }

    public double remainingCooldown(String actionId) {
        return cooldowns.getOrDefault(actionId, 0.0);
    }

    public void setCooldown(String actionId, double seconds) {
        if (seconds > 0) {
            cooldowns.put(actionId, seconds);
        }
    }

    public void tickCooldowns(double dt) {
        if (cooldowns.isEmpty()) {
            return;
        }
        List<String> expired = null;
        for (Map.Entry<String, Double> entry : cooldowns.entrySet()) {
            double next = entry.getValue() - dt;
            if (next <= 0) {
                if (expired == null) {
                    expired = new ArrayList<>();
                }
                expired.add(entry.getKey());
            } else {
                entry.setValue(next);
            }
        }
        if (expired != null) {
            for (String key : expired) {
                cooldowns.remove(key);
            }
        }
    }

    public static String keyLabel(int keyCode) {
        if (keyCode < 0) {
            return "--";
        }
        return switch (keyCode) {
            case KeyEvent.VK_SPACE -> "SPC";
            case KeyEvent.VK_BACK_SPACE -> "BSP";
            case KeyEvent.VK_DELETE -> "DEL";
            default -> KeyEvent.getKeyText(keyCode);
        };
    }

    private record ActionPreset(ActionBarSlot.Kind kind, String id) {
    }
}
