package nl.saxion.game.yourgamename;

import nl.saxion.gameapp.GameApp;

/** Alle geluidseffecten op een plek. Het getal is hoe hard het klinkt (0 t/m 1). */
public enum Sfx {
    BOW("bow", 0.175f),
    SWING("swing", 0.15f),
    BLOCK("block", 0.2f),
    ENEMY_HIT("enemy_hit", 0.175f),
    ENEMY_DEATH("enemy_death", 0.2f),
    PLAYER_HURT("player_hurt", 0.225f),
    DASH("dash", 0.15f),
    JUMP("jump", 0.1f),
    ENRAGE("enrage", 0.35f),
    SLAM("slam", 0.35f),
    CHARGE("charge", 0.3f),
    PERFECT("perfect", 0.225f),
    HEAL("heal", 0.225f),
    COIN_DROP("coin_drop", 0.15f),
    COIN_PICKUP("coin_pickup", 0.1f),
    GATE("gate", 0.3f),
    // bewakers
    ROAR_WOLF("roar_wolf", 0.3f),
    ROAR_BEAR("roar_bear", 0.375f),
    ROAR_ORC("roar_orc", 0.325f),
    ROAR_RIDER("roar_rider", 0.3f),
    BOSS_ATTACK("boss_attack", 0.225f),
    BOSS_HIT("boss_hit", 0.225f),
    BOSS_DEATH("boss_death", 0.4f),
    ARENA_SEAL("arena_seal", 0.275f),
    ROAR_DEMON("roar_demon", 0.35f),
    FIRE("fire", 0.25f);

    /** Zo snel achter elkaar speelt hetzelfde geluid niet nog een keer (anders wordt het een muur). */
    private static final long MIN_GAP_MILLIS = 50;

    private final String key;
    private final String path;
    private final float volume;
    private long lastPlayed;

    Sfx(String name, float volume) {
        this.key = "sfx_" + name;
        this.path = "audio/sfx_" + name + ".wav";
        this.volume = volume;
    }

    public static void load() {
        for (Sfx sfx : values()) {
            GameApp.addSound(sfx.key, sfx.path);
        }
    }

    public static void dispose() {
        for (Sfx sfx : values()) {
            GameApp.disposeSound(sfx.key);
        }
    }

    public void play() {
        long now = System.currentTimeMillis();
        if (now - lastPlayed >= MIN_GAP_MILLIS && GameApp.hasSound(key)) {
            lastPlayed = now;
            GameApp.playSound(key, volume);
        }
    }
}
