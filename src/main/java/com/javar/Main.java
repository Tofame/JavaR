package com.javar;

import com.javar.engine.GameConfig;
import com.javar.engine.GameEngine;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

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

            JFrame window = new JFrame(GameConfig.TITLE);
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setResizable(false);
            window.setLayout(new BorderLayout());
            window.add(engine.canvas(), BorderLayout.CENTER);
            window.pack();
            window.setLocationRelativeTo(null);
            window.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    engine.stop();
                }
            });
            window.setVisible(true);
            engine.canvas().requestFocusInWindow();
            engine.start();
        });
    }
}
