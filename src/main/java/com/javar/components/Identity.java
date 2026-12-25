package com.javar.components;

/**
 * Display identity and overhead nameplate/bar visibility flags.
 */
public final class Identity {

    public String name;
    public Faction faction;
    public boolean showName;
    public boolean showHealthBar;
    public boolean showManaBar;

    public Identity(String name, Faction faction, boolean showName, boolean showHealthBar, boolean showManaBar) {
        this.name = name;
        this.faction = faction;
        this.showName = showName;
        this.showHealthBar = showHealthBar;
        this.showManaBar = showManaBar;
    }
}
