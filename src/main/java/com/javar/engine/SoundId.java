package com.javar.engine;

/**
 * All audio tracks and sound effects bundled in {@code src/main/resources/sound/}.
 */
public enum SoundId {
    MUSIC_ADVENTURE("sound/BlueBoyAdventure.wav"),
    MUSIC_DUNGEON("sound/Dungeon.wav"),
    MUSIC_BOSS("sound/FinalBattle.wav"),
    MUSIC_MERCHANT("sound/Merchant.wav"),

    SFX_CURSOR("sound/cursor.wav"),
    SFX_COIN("sound/coin.wav"),
    SFX_POWERUP("sound/powerup.wav"),
    SFX_UNLOCK("sound/unlock.wav"),
    SFX_DOOR_OPEN("sound/dooropen.wav"),
    SFX_HIT_MONSTER("sound/hitmonster.wav"),
    SFX_RECEIVE_DAMAGE("sound/receivedamage.wav"),
    SFX_BLOCKED("sound/blocked.wav"),
    SFX_PARRY("sound/parry.wav"),
    SFX_BURNING("sound/burning.wav"),
    SFX_LEVEL_UP("sound/levelup.wav"),
    SFX_SPEAK("sound/speak.wav"),
    SFX_FANFARE("sound/fanfare.wav"),
    SFX_GAME_OVER("sound/gameover.wav"),
    SFX_SLEEP("sound/sleep.wav"),
    SFX_STAIRS("sound/stairs.wav");

    private final String resourcePath;

    SoundId(String resourcePath) {
        this.resourcePath = resourcePath;
    }

    public String resourcePath() {
        return resourcePath;
    }
}
