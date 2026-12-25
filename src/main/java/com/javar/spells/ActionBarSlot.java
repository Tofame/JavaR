package com.javar.spells;

/**
 * Single configurable slot on the player's spell/action hotbar.
 */
public final class ActionBarSlot {

    public enum Kind {
        SPELL,
        ITEM
    }

    public Kind kind;
    public String actionId;
    public int keyCode; // KeyEvent.VK_* or -1 if unbound

    public ActionBarSlot(Kind kind, String actionId, int keyCode) {
        this.kind = kind;
        this.actionId = actionId;
        this.keyCode = keyCode;
    }
}
