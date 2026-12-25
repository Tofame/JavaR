package com.javar.engine;

import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.BitSet;

/**
 * Thread-safe keyboard and mouse input snapshot supporting clicks, drags, and releases.
 */
public final class InputState {

    public record DragRelease(int startX, int startY, int endX, int endY) {
    }

    private final BitSet held = new BitSet(512);
    private final BitSet justPressed = new BitSet(512);

    private int mouseX = -1;
    private int mouseY = -1;
    private boolean leftDown = false;
    private boolean leftJustPressed = false;
    private boolean leftDoubleClick = false;
    private boolean rightJustPressed = false;
    private int pressX = -1;
    private int pressY = -1;
    private int rightClickX = -1;
    private int rightClickY = -1;
    private DragRelease pendingLeftRelease = null;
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

    public synchronized void onMousePressed(int button, int x, int y, int clickCount) {
        this.mouseX = x;
        this.mouseY = y;
        if (button == MouseEvent.BUTTON1) {
            this.leftDown = true;
            this.leftJustPressed = true;
            this.leftDoubleClick = clickCount >= 2;
            this.pressX = x;
            this.pressY = y;
        } else if (button == MouseEvent.BUTTON3) {
            this.rightJustPressed = true;
            this.rightClickX = x;
            this.rightClickY = y;
        }
    }

    public synchronized void onMousePressed(int button, int x, int y) {
        onMousePressed(button, x, y, 1);
    }

    public synchronized void onMouseReleased(int button, int x, int y) {
        this.mouseX = x;
        this.mouseY = y;
        if (button == MouseEvent.BUTTON1 && this.leftDown) {
            this.leftDown = false;
            this.pendingLeftRelease = new DragRelease(this.pressX, this.pressY, x, y);
        }
    }

    public synchronized void clearAll() {
        held.clear();
        justPressed.clear();
        leftDown = false;
        leftJustPressed = false;
        rightJustPressed = false;
        pendingLeftRelease = null;
        lastPressedKeyCode = -1;
    }

    public synchronized void clearJustPressed() {
        justPressed.clear();
        leftJustPressed = false;
        rightJustPressed = false;
        pendingLeftRelease = null;
        lastPressedKeyCode = -1;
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

    public synchronized int consumeAnyPressedKey() {
        int key = lastPressedKeyCode;
        lastPressedKeyCode = -1;
        if (key >= 0 && key < 512) {
            justPressed.clear(key);
        }
        return key;
    }

    public synchronized int mouseX() {
        return mouseX;
    }

    public synchronized int mouseY() {
        return mouseY;
    }

    public synchronized boolean isLeftDown() {
        return leftDown;
    }

    public synchronized boolean isLastLeftDoubleClick() {
        return leftDoubleClick;
    }

    public synchronized Point consumeLeftClick() {
        if (!leftJustPressed) {
            return null;
        }
        leftJustPressed = false;
        return new Point(pressX, pressY);
    }

    public synchronized Point consumeRightClick() {
        if (!rightJustPressed) {
            return null;
        }
        rightJustPressed = false;
        return new Point(rightClickX, rightClickY);
    }

    public synchronized DragRelease consumeLeftRelease() {
        DragRelease rel = pendingLeftRelease;
        pendingLeftRelease = null;
        return rel;
    }

    public synchronized boolean isShiftHeld() {
        return isHeld(KeyEvent.VK_SHIFT);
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
