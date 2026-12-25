package com.javar.components;

/**
 * Multi-line dialogue script attached to interactive NPCs or signs.
 */
public final class Dialogue {

    public final String[] lines;
    public int index = 0;

    public Dialogue(String... lines) {
        this.lines = lines == null || lines.length == 0 ? new String[]{"..."} : lines;
    }

    public String nextLine() {
        String line = lines[index];
        index = (index + 1) % lines.length;
        return line;
    }
}
