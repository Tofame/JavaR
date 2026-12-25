package com.javar.engine;

import com.javar.render.GameCanvas;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Manages the resizable/maximizable {@link JFrame} and switches cleanly between
 * Windowed, Maximized, and Borderless Fullscreen modes at runtime.
 */
public final class WindowManager {

    private final JFrame frame;
    private final GameCanvas canvas;
    private boolean currentlyUndecorated = false;

    public WindowManager(GameCanvas canvas, Runnable onClose) {
        this.canvas = canvas;
        this.frame = new JFrame(GameConfig.TITLE);
        this.frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.frame.setResizable(true);
        this.frame.setMinimumSize(new Dimension(800, 600));
        this.frame.setLayout(new BorderLayout());
        this.frame.add(canvas, BorderLayout.CENTER);
        this.frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                onClose.run();
            }
        });
    }

    public void showInitial(GameSettings settings) {
        applySettingsInternal(settings, true);
        frame.setVisible(true);
        canvas.requestFocusInWindow();
    }

    public void applySettings(GameSettings settings) {
        if (SwingUtilities.isEventDispatchThread()) {
            applySettingsInternal(settings, false);
        } else {
            SwingUtilities.invokeLater(() -> applySettingsInternal(settings, false));
        }
    }

    private void applySettingsInternal(GameSettings settings, boolean initial) {
        boolean wantUndecorated = settings.displayMode == GameSettings.DisplayMode.BORDERLESS_FULLSCREEN;

        if (!initial && wantUndecorated != currentlyUndecorated) {
            frame.dispose();
            frame.setUndecorated(wantUndecorated);
            currentlyUndecorated = wantUndecorated;
            frame.setVisible(true);
        } else if (initial) {
            frame.setUndecorated(wantUndecorated);
            currentlyUndecorated = wantUndecorated;
        }

        switch (settings.displayMode) {
            case WINDOWED -> {
                frame.setExtendedState(JFrame.NORMAL);
                GameSettings.Resolution res = settings.resolution();
                canvas.setPreferredSize(new Dimension(res.width(), res.height()));
                frame.pack();
                frame.setLocationRelativeTo(null);
            }
            case MAXIMIZED -> {
                GameSettings.Resolution res = settings.resolution();
                canvas.setPreferredSize(new Dimension(res.width(), res.height()));
                if (initial) {
                    frame.pack();
                    frame.setLocationRelativeTo(null);
                }
                frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            }
            case BORDERLESS_FULLSCREEN -> {
                GraphicsConfiguration gc = frame.getGraphicsConfiguration();
                Rectangle screenBounds = gc != null
                        ? gc.getBounds()
                        : new Rectangle(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
                frame.setExtendedState(JFrame.NORMAL);
                frame.setBounds(screenBounds);
            }
        }

        frame.revalidate();
        canvas.requestFocusInWindow();
    }
}
