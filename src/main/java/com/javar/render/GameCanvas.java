package com.javar.render;

import com.javar.engine.GameConfig;
import com.javar.engine.InputState;

import java.awt.Canvas;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferStrategy;
import java.util.function.Consumer;

/**
 * Triple-buffered AWT {@link Canvas} providing tear-free active rendering and direct keyboard focus.
 */
public final class GameCanvas extends Canvas {

    public GameCanvas(InputState input) {
        setPreferredSize(new Dimension(GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT));
        setMinimumSize(new Dimension(GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT));
        setMaximumSize(new Dimension(GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT));
        setIgnoreRepaint(true);
        setFocusable(true);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                input.onKeyPressed(e.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent e) {
                input.onKeyReleased(e.getKeyCode());
            }
        });
    }

    public void renderFrame(Consumer<Graphics2D> painter) {
        BufferStrategy bs = getBufferStrategy();
        if (bs == null) {
            createBufferStrategy(3);
            return;
        }
        Graphics2D g = (Graphics2D) bs.getDrawGraphics();
        try {
            UiStyle.enableQualityHints(g);
            painter.accept(g);
        } finally {
            g.dispose();
        }
        if (!bs.contentsLost()) {
            bs.show();
        }
    }
}
