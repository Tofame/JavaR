package com.javar.engine;

import java.awt.event.KeyEvent;
import java.util.BitSet;

/**
 * Thread-safe keyboard input snapshot distinguishing held keys from single-tick edge presses.
 */
public final class InputState {

    private final BitSet held = new BitSet(512);
    private final BitSet justPressed = new BitSet(512);

    public synchronized void onKeyPressed(int keyCode) {
        if (keyCode < 0 || keyCode >= 512) {
            return;
        }
        if (!held.get(keyCode)) {
            justPressed.set(keyCode);
        }
        held.set(keyCode);
    }

    public synchronized void onKeyReleased(int keyCode) {
        if (keyCode < 0 || keyCode >= 512) {
            return;
        }
        held.clear(keyCode);
    }

    public synchronized void clearAll() {
        held.clear();
        justPressed.clear();
    }

    public synchronized void clearJustPressed() {
        justPressed.clear();
    }

    public synchronized boolean isHeld(int keyCode) {
        return keyCode >= 0 && keyCode < 512 && held.get(keyCode);
    }

    public synchronized boolean consumePressed(int keyCode) {
        if (keyCode >= 0 && keyCode < 512 && justPressed.get(keyCode)) {
            justPressed.clear(keyCode);
            return true;
        }
        return false;
    }

    public synchronized boolean isMoveUp() {
        return isHeld(KeyEvent.VK_W) || isHeld(KeyEvent.VK_UP);
    }

    public synchronized boolean isMoveDown() {
        return isHeld(KeyEvent.VK_S) || isHeld(KeyEvent.VK_DOWN);
    }

    public synchronized boolean isMoveLeft() {
        return isHeld(KeyEvent.VK_A) || isHeld(KeyEvent.VK_LEFT);
    }

    public synchronized boolean isMoveRight() {
        return isHeld(KeyEvent.VK_D) || isHeld(KeyEvent.VK_RIGHT);
    }
}
