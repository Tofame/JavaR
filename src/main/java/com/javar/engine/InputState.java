package com.javar.engine;

import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.BitSet;

/**
 * Thread-safe keyboard and mouse input snapshot distinguishing held state from single-tick edge events.
 */
public final class InputState {

    private final BitSet held = new BitSet(512);
    private final BitSet justPressed = new BitSet(512);

    private int mouseX = -1;
    private int mouseY = -1;
    private boolean leftClicked = false;
    private boolean rightClicked = false;
    private int clickX = -1;
    private int clickY = -1;
    private int lastPressedKeyCode = -1;

    public synchronized void onKeyPressed(int keyCode) {
        if (keyCode < 0 || keyCode >= 512) {
            return;
        }
        if (!held.get(keyCode)) {
            justPressed.set(keyCode);
            lastPressedKeyCode = keyCode;
        }
        held.set(keyCode);
    }

    public synchronized void onKeyReleased(int keyCode) {
        if (keyCode < 0 || keyCode >= 512) {
            return;
        }
        held.clear(keyCode);
    }

    public synchronized void onMouseMoved(int x, int y) {
        this.mouseX = x;
        this.mouseY = y;
    }

    public synchronized void onMousePressed(int button, int x, int y) {
        this.mouseX = x;
        this.mouseY = y;
        this.clickX = x;
        this.clickY = y;
        if (button == MouseEvent.BUTTON1) {
            this.leftClicked = true;
        } else if (button == MouseEvent.BUTTON3) {
            this.rightClicked = true;
        }
    }

    public synchronized void clearAll() {
        held.clear();
        justPressed.clear();
        leftClicked = false;
        rightClicked = false;
        lastPressedKeyCode = -1;
    }

    public synchronized void clearJustPressed() {
        justPressed.clear();
        leftClicked = false;
        rightClicked = false;
        lastPressedKeyCode = -1;
    }

    public synchronized int consumeAnyPressedKey() {
        int key = lastPressedKeyCode;
        lastPressedKeyCode = -1;
        if (key >= 0 && key < 512) {
            justPressed.clear(key);
        }
        return key;
    }

    public synchronized boolean isShiftHeld() {
        return isHeld(KeyEvent.VK_SHIFT);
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

    public synchronized int mouseX() {
        return mouseX;
    }

    public synchronized int mouseY() {
        return mouseY;
    }

    public synchronized Point consumeLeftClick() {
        if (!leftClicked) {
            return null;
        }
        leftClicked = false;
        return new Point(clickX, clickY);
    }

    public synchronized Point consumeRightClick() {
        if (!rightClicked) {
            return null;
        }
        rightClicked = false;
        return new Point(clickX, clickY);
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
