package com.javar.components;

/**
 * Marker component tagging the player-controlled entity and its chosen RPG class.
 */
public final class PlayerTag {

    public CharacterClass characterClass;

    public PlayerTag(CharacterClass characterClass) {
        this.characterClass = characterClass == null ? CharacterClass.WARRIOR : characterClass;
    }
}
