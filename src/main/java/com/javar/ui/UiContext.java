package com.javar.ui;

import com.javar.ecs.World;
import com.javar.engine.AssetManager;
import com.javar.engine.AudioManager;
import com.javar.engine.Camera;
import com.javar.engine.GameSettings;
import com.javar.engine.InputState;
import com.javar.engine.SessionState;
import com.javar.items.ItemInstance;

/**
 * Shared context passed to all {@link MiniWindow} render and input callbacks.
 */
public final class UiContext {

    public final World world;
    public final AssetManager assets;
    public final AudioManager audio;
    public final SessionState session;
    public final Camera camera;
    public final InputState input;
    public final GameSettings settings;
    public final UiWindowManager windows;

    private ItemInstance hoveredItem;

    public UiContext(
            World world,
            AssetManager assets,
            AudioManager audio,
            SessionState session,
            Camera camera,
            InputState input,
            GameSettings settings,
            UiWindowManager windows
    ) {
        this.world = world;
        this.assets = assets;
        this.audio = audio;
        this.session = session;
        this.camera = camera;
        this.input = input;
        this.settings = settings;
        this.windows = windows;
    }

    public int mouseX() {
        return input.mouseX();
    }

    public int mouseY() {
        return input.mouseY();
    }

    public void clearHoveredItem() {
        this.hoveredItem = null;
    }

    public void setHoveredItem(ItemInstance item) {
        if (item != null) {
            this.hoveredItem = item;
        }
    }

    public ItemInstance hoveredItem() {
        return hoveredItem;
    }
}
