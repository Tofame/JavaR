package com.javar;

import com.javar.engine.GameEngine;
import com.javar.engine.WindowManager;

import javax.swing.SwingUtilities;

/**
 * Application entry point for JavaR 2.0 (ECS RPG Engine).
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        // Enable hardware-accelerated 2D pipeline where available
        System.setProperty("sun.java2d.opengl", "true");

        SwingUtilities.invokeLater(() -> {
            GameEngine engine = new GameEngine();
            WindowManager windowManager = new WindowManager(engine.canvas(), engine::stop);
            engine.attachWindowManager(windowManager);
            windowManager.showInitial(engine.settings());
            engine.start();
        });
    }
}
