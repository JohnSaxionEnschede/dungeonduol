package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.game.yourgamename.Deathscreen;
import nl.saxion.game.yourgamename.Monster;
import nl.saxion.game.yourgamename.PauseMenu;
import nl.saxion.game.yourgamename.Platform;
import nl.saxion.game.yourgamename.Player;
import nl.saxion.game.yourgamename.PlayerAssets;
import nl.saxion.game.yourgamename.Terrain;
import nl.saxion.game.yourgamename.YourGameScreen;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Level 1 - Crystal Dungeon.
 * <p>
 * Een side-scroller van links naar rechts door een kristalgrot met trappen, plateaus en kuilen met spikes.
 * <ul>
 *     <li>4 waves (skeletons met schild, greatsword skeletons, skeleton archers en bats).
 *     Tijdens een wave gaat de arena op slot tot alles verslagen is; er staan nooit meer dan een paar
 *     vijanden tegelijk op het scherm.</li>
 *     <li>Een werewolf (op een verhoging) en een werebear (op een kristalplateau) die hun gebied bewaken.</li>
 *     <li>Aan het eind een poort: die gaat open na de laatste wave; loop erdoor om het level te halen.</li>
 * </ul>
 */
public class Level1Screen extends ScalableGameScreen {

    // ---------------- afmetingen ----------------
    private static final float TILE = 48f;                 // 16px tiles, 3x vergroot
    private static final float PIXEL = 3f;
    private static final int COLUMNS = 208;
    private static final float LEVEL_WIDTH = COLUMNS * TILE;
    private static final float GATE_X = LEVEL_WIDTH - 264f;     // midden van de poort
    private static final float GATE_SCALE = 6f;
    private static final float GATE_OPEN_DURATION = 1.2f;
    private static final float VIEW_MARGIN = 40f;
    private static final float BACKGROUND_BOTTOM = TILE;
    private static final int PIT_HEIGHT = 1;                    // kuilen: 1 tegel hoog, met spikes
    private static final int SPIKE_DAMAGE = 15;

    /**
     * De grond: {eerste kolom, kolom erna, hoogte in tegels}. Een kolom is 48px.
     * Arena's en de gebieden van de werewolf/werebear zijn vlak, de rest gaat op en neer.
     */
    private static final int[][] TERRAIN = {
            {0, 8, 3}, {8, 12, 4}, {12, 14, 3},
            {14, 46, 3},                              // wave 1
            {46, 49, 4}, {49, 52, 5}, {52, 55, PIT_HEIGHT},
            {55, 72, 4},                              // werewolf
            {72, 75, 3}, {75, 77, 2},
            {77, 108, 2},                             // wave 2 (lager gelegen grot)
            {108, 111, 3}, {111, 114, PIT_HEIGHT}, {114, 117, 4},
            {117, 137, 5},                            // werebear (kristalplateau)
            {137, 140, 4}, {140, 143, 3},
            {143, 174, 3},                            // wave 3
            {174, 177, PIT_HEIGHT},
            {177, COLUMNS, 4},                        // wave 4 + de poort
    };

    /** Zwevende platforms: {x, aantal tegels, hoogte van het loopvlak boven de grond eronder}. */
    private static final float[][] PLATFORMS = {
            {1104f, 4, 130f}, {1584f, 3, 250f}, {1872f, 3, 130f},
            {2528f, 1, 150f},
            {2880f, 3, 130f}, {3168f, 3, 130f},
            {3984f, 4, 130f}, {4320f, 3, 250f}, {4704f, 4, 130f},
            {5376f, 1, 110f},
            {5856f, 3, 130f}, {6048f, 2, 250f}, {6288f, 3, 130f},
            {7200f, 4, 130f}, {7680f, 3, 250f}, {7968f, 4, 130f},
            {8400f, 1, 110f},
            {8880f, 4, 130f}, {9168f, 3, 250f},
    };

    // ---------------- waves en spelers ----------------
    private static final float SPAWN_INTERVAL = 1.7f;
    private static final float FIRST_SPAWN_DELAY = 1.0f;
    private static final int REVIVE_HEALTH = 50;
    private static final int WAVE_CLEAR_HEAL = 20;
    private static final float SHIELD_BASH_STUN_TIME = 1.0f;
    private static final float BARRAGE_FRAME_TIME = 0.07f;
    private static final int BARRAGE_DAMAGE = 30;
    private static final float BARRAGE_RADIUS = 120f;
    private static final float HEALTH_BAR_WIDTH = 300f;
    private static final float HEALTH_BAR_HEIGHT = 24f;
    private static final float HEALTH_BAR_MARGIN = 35f;

    // ---------------- kleuren ----------------
    private static final Color BACKGROUND_TINT = new Color(0.72f, 0.76f, 0.9f, 1f);
    private static final Color PILLAR_TINT = new Color(0.55f, 0.58f, 0.75f, 1f);
    private static final Color BACKDROP_TINT = new Color(0.7f, 0.72f, 0.85f, 1f);
    private static final Color CEILING_TINT = new Color(0.42f, 0.44f, 0.6f, 1f);

    /** Lege rijen onderaan elk plaatje (in pixels van 16x16), zodat alles precies op de grond staat. */
    private static final Map<String, Integer> BOTTOM_EMPTY = new HashMap<>();

    static {
        BOTTOM_EMPTY.put("cr_barrel", 2);
        BOTTOM_EMPTY.put("cr_crate", 3);
        BOTTOM_EMPTY.put("cr_crate_reinforced", 2);
        BOTTOM_EMPTY.put("cr_pot", 1);
        BOTTOM_EMPTY.put("cr_chest", 3);
        BOTTOM_EMPTY.put("cr_candelabra", 2);
        BOTTOM_EMPTY.put("cr_statuette", 3);
        BOTTOM_EMPTY.put("cr_broken_pillar", 3);
        BOTTOM_EMPTY.put("cr_bookshelf", 3);
        BOTTOM_EMPTY.put("cr_crystals", 3);
    }

    // ---------------- kleine hulpklassen ----------------

    private static final class Spawn {
        final Monster.Kind kind;
        final boolean fromRight;

        Spawn(Monster.Kind kind, boolean fromRight) {
            this.kind = kind;
            this.fromRight = fromRight;
        }
    }

    private static final class Wave {
        final float triggerX;
        final float centerX;
        final int maxAlive;
        final float rightSpawnX;
        final Spawn[] spawns;
        final List<Monster> members = new ArrayList<>();
        float groundY;
        int spawned;
        float spawnTimer;

        Wave(float triggerX, float centerX, int maxAlive, float rightSpawnX, Spawn... spawns) {
            this.triggerX = triggerX;
            this.centerX = centerX;
            this.maxAlive = maxAlive;
            this.rightSpawnX = rightSpawnX;
            this.spawns = spawns;
        }

        int aliveCount() {
            int count = 0;
            for (Monster monster : members) {
                if (monster.isAlive()) {
                    count++;
                }
            }
            return count;
        }

        boolean isCleared() {
            return spawned == spawns.length && aliveCount() == 0;
        }

        int remaining() {
            return spawns.length - spawned + aliveCount();
        }
    }

    /** Decoratie die op de grond staat; de hoogte wordt uit het terrein gehaald. */
    private static final class Decor {
        final String texture;
        final float x;
        final float scale;
        final boolean background;
        final float stackOffset;   // bovenop iets anders (bv. kist op kist)
        float y;

        Decor(String texture, float x, float scale, boolean background, float stackOffset) {
            this.texture = texture;
            this.x = x;
            this.scale = scale;
            this.background = background;
            this.stackOffset = stackOffset;
        }
    }

    private static final class FloatingText {
        final String text;
        final String color;
        final float x;
        float y;
        float time;

        FloatingText(String text, String color, float x, float y) {
            this.text = text;
            this.color = color;
            this.x = x;
            this.y = y;
        }
    }

    /** Zwevend glinsterend kristalstofje. */
    private static final class Sparkle {
        float x;
        float y;
        final float speed;
        final float life;
        final boolean purple;
        float time;

        Sparkle(float x, float y, float speed, float life, boolean purple) {
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.life = life;
            this.purple = purple;
        }
    }

    // ---------------- toestand ----------------

    private final Player player1;   // knight
    private final Player player2;   // archer
    private final Player[] players;
    private final float[] lastSafeX = new float[2];
    private final PauseMenu pauseMenu = new PauseMenu();

    private final int[] heights = new int[COLUMNS];        // grondhoogte per kolom (tegels)
    private final int[] ceiling = new int[COLUMNS];        // plafonddikte per kolom (tegels)
    private final Terrain terrain = this::groundHeight;
    private final Platform[] platforms;
    private final float[] platformX;
    private final float[] platformSurface;
    private final int[] platformTiles;
    private final List<Decor> decor = new ArrayList<>();
    private final float[] pillars = {470f, 1150f, 1800f, 2950f, 3560f, 4100f, 4750f, 5540f,
            5950f, 6300f, 6800f, 7250f, 7900f, 8650f, 9400f};

    private final List<Monster> monsters = new ArrayList<>();
    private final List<Monster.Projectile> enemyArrows = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private final List<Sparkle> sparkles = new ArrayList<>();
    private Wave[] waves;
    private Wave activeWave;
    private int wavesCleared;

    private float cameraX;
    private float levelTime;
    private float gateOpenTime;
    private float completeTime;
    private String bannerText = "";
    private String bannerSubText = "";
    private float bannerTime;

    private float barrageTime = -1f;
    private float barrageX;
    private float barrageY;
    private boolean barrageHit;

    private final Color textColor = new Color();
    private final Color overlayColor = new Color(0f, 0f, 0f, 0f);
    private final Color sparkleColor = new Color();

    public Level1Screen() {
        super(1280, 720);
        player1 = YourGameScreen.createPlayer("knight", 200f, true);
        player2 = YourGameScreen.createPlayer("archer", 330f, false);
        players = new Player[]{player1, player2};

        for (int[] segment : TERRAIN) {
            for (int column = segment[0]; column < segment[1]; column++) {
                heights[column] = segment[2];
            }
        }
        for (int column = 0; column < COLUMNS; column++) {
            ceiling[column] = 1 + hash(column / 2, 31) % 2;   // 1 of 2 tegels dik, in blokjes van 2
        }

        platforms = new Platform[PLATFORMS.length];
        platformX = new float[PLATFORMS.length];
        platformSurface = new float[PLATFORMS.length];
        platformTiles = new int[PLATFORMS.length];
        for (int i = 0; i < PLATFORMS.length; i++) {
            float x = PLATFORMS[i][0];
            int tiles = (int) PLATFORMS[i][1];
            float width = tiles * TILE;
            float surface = groundHeight(x, x + width) + PLATFORMS[i][2];
            platformX[i] = x;
            platformTiles[i] = tiles;
            platformSurface[i] = surface;
            platforms[i] = new Platform(x + 4f, surface, width - 8f);
        }
        buildDecor();
    }

    private void buildDecor() {
        // achtergrond
        decor.add(new Decor("cr_bookshelf", 250f, 4f, true, 0f));
        decor.add(new Decor("cr_broken_pillar", 2750f, 4f, true, 0f));
        decor.add(new Decor("cr_broken_pillar", 5200f, 4f, true, 0f));
        decor.add(new Decor("cr_broken_pillar", 8000f, 4f, true, 0f));
        decor.add(new Decor("cv_stone_arch", 3800f, 6f, true, 0f));
        decor.add(new Decor("cv_stone_arch", 6650f, 6f, true, 0f));
        decor.add(new Decor("cv_stone_arch", 9450f, 6f, true, 0f));

        // grote kristallen
        float[] crystals = {620f, 1300f, 2050f, 2380f, 3150f, 3900f, 4600f, 5050f, 5700f,
                6150f, 6450f, 7050f, 7700f, 8150f, 8700f, 9500f, 9840f};
        for (float x : crystals) {
            decor.add(new Decor("cr_crystals", x, 3f, false, 0f));
        }
        // spullen
        decor.add(new Decor("cr_barrel", 40f, 3f, false, 0f));
        decor.add(new Decor("cr_crate", 90f, 3f, false, 0f));
        decor.add(new Decor("cr_crate_reinforced", 88f, 3f, false, 10 * PIXEL));
        decor.add(new Decor("cr_pot", 140f, 3f, false, 0f));
        decor.add(new Decor("cr_candelabra", 1620f, 3f, false, 0f));
        decor.add(new Decor("cr_candelabra", 4250f, 3f, false, 0f));
        decor.add(new Decor("cr_statuette", 3350f, 3f, false, 0f));
        decor.add(new Decor("cr_candelabra", 7420f, 3f, false, 0f));
        decor.add(new Decor("cr_candelabra", 9050f, 3f, false, 0f));
        decor.add(new Decor("cr_barrel", 5560f, 3f, false, 0f));
        decor.add(new Decor("cr_pot", 6700f, 3f, false, 0f));
        decor.add(new Decor("cr_chest", 9880f, 3f, false, 0f));
    }

    /** Zet decoratie precies op de grond (kan pas als de plaatjes geladen zijn). */
    private void placeDecor() {
        for (Decor item : decor) {
            float width = GameApp.getTextureWidth(item.texture) * item.scale;
            float ground = groundHeight(item.x, item.x + width);
            item.y = ground + item.stackOffset - BOTTOM_EMPTY.getOrDefault(item.texture, 0) * item.scale;
        }
    }

    private Wave[] createWaves() {
        float finalCenter = LEVEL_WIDTH - 640f;
        float noGate = -1f;
        return new Wave[]{
                new Wave(1440f, 1440f, 2, noGate,
                        new Spawn(Monster.Kind.SKELETON, true),
                        new Spawn(Monster.Kind.SKELETON, false),
                        new Spawn(Monster.Kind.SKELETON, true)),
                new Wave(4416f, 4416f, 3, noGate,
                        new Spawn(Monster.Kind.SKELETON, true),
                        new Spawn(Monster.Kind.BAT, false),
                        new Spawn(Monster.Kind.SKELETON_ARCHER, true),
                        new Spawn(Monster.Kind.BAT, true),
                        new Spawn(Monster.Kind.SKELETON, false)),
                new Wave(7584f, 7584f, 3, noGate,
                        new Spawn(Monster.Kind.GREATSWORD_SKELETON, true),
                        new Spawn(Monster.Kind.BAT, false),
                        new Spawn(Monster.Kind.SKELETON, false),
                        new Spawn(Monster.Kind.SKELETON_ARCHER, true),
                        new Spawn(Monster.Kind.BAT, true),
                        new Spawn(Monster.Kind.SKELETON, true)),
                new Wave(finalCenter - 250f, finalCenter, 3, GATE_X,
                        new Spawn(Monster.Kind.SKELETON, true),
                        new Spawn(Monster.Kind.SKELETON_ARCHER, true),
                        new Spawn(Monster.Kind.BAT, false),
                        new Spawn(Monster.Kind.GREATSWORD_SKELETON, false),
                        new Spawn(Monster.Kind.SKELETON, true),
                        new Spawn(Monster.Kind.BAT, true),
                        new Spawn(Monster.Kind.SKELETON_ARCHER, false),
                        new Spawn(Monster.Kind.GREATSWORD_SKELETON, true))
        };
    }

    // ---------------- terrein ----------------

    /** Hoogste grond tussen left en right. */
    private float groundHeight(float left, float right) {
        int first = MathUtils.clamp((int) Math.floor(left / TILE), 0, COLUMNS - 1);
        int last = MathUtils.clamp((int) Math.floor(right / TILE), 0, COLUMNS - 1);
        int highest = 0;
        for (int column = first; column <= last; column++) {
            highest = Math.max(highest, heights[column]);
        }
        return highest * TILE;
    }

    private float groundAt(float x) {
        return groundHeight(x, x);
    }

    private float ceilingBottom(float x) {
        int column = MathUtils.clamp((int) Math.floor(x / TILE), 0, COLUMNS - 1);
        return getWorldHeight() - ceiling[column] * TILE;
    }

    // ---------------- show / hide ----------------

    @Override
    public void show() {
        player1.reset(groundAt(200f));
        player2.reset(groundAt(330f));
        player1.setDebugKeys(false);
        player2.setDebugKeys(false);
        lastSafeX[0] = player1.getX();
        lastSafeX[1] = player2.getX();

        monsters.clear();
        enemyArrows.clear();
        floatingTexts.clear();
        sparkles.clear();
        waves = createWaves();
        for (Wave wave : waves) {
            wave.groundY = groundAt(wave.centerX);
        }
        activeWave = null;
        wavesCleared = 0;
        monsters.add(Monster.stationed(Monster.Kind.WEREWOLF, groundAt(3050f), 2800f, 3300f));
        monsters.add(Monster.stationed(Monster.Kind.WEREBEAR, groundAt(6100f), 5800f, 6400f));

        levelTime = 0f;
        gateOpenTime = -1f;
        completeTime = -1f;
        barrageTime = -1f;
        showBanner("LEVEL 1", "The Crystal Dungeon - reach the gate");

        cameraX = getWorldWidth() / 2f;
        getWorldCamera().position.set(cameraX, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();
        pauseMenu.reset(getWorldHeight());

        PlayerAssets.load();
        Monster.loadAssets();
        loadTiles();
        placeDecor();
        GameApp.addFont("lvlSmall", "fonts/basic.ttf", 18, true);
        GameApp.addFont("lvlMid", "fonts/basic.ttf", 30, true);
        GameApp.addFont("lvlBig", "fonts/basic.ttf", 64, true);
        GameApp.addFont("pauseMenuFont", "fonts/basic.ttf", 32, true);
        GameApp.addFont("pauseTitleFont", "fonts/basic.ttf", 64, true);
    }

    private static final String[] CRYSTAL_OBJECTS = {
            "barrel", "bookshelf", "broken_pillar", "candelabra", "chest",
            "crate", "crate_reinforced", "crystals", "pot", "statuette"
    };
    private static final String[] CRYSTAL_TILES = {"r3c1", "r3c2", "r4c1"};
    private static final String[] CAVERN_TILES = {
            "crystal_blue", "crystal_purple", "hanging_vines", "mossy_brick", "platform_crystal_underside",
            "platform_left", "platform_middle", "platform_right", "spike_trap", "stone_arch", "stone_brick",
            "stone_cracked", "stone_floor_edge", "stone_pillar", "stone_rock"
    };

    private void loadTiles() {
        for (String tile : CRYSTAL_TILES) {
            addPixelTexture("cr_" + tile, "tiles/crystal/tiles/tile_" + tile + ".png");
        }
        for (String object : CRYSTAL_OBJECTS) {
            addPixelTexture("cr_" + object, "tiles/crystal/objects/" + object + ".png");
        }
        for (String tile : CAVERN_TILES) {
            addPixelTexture("cv_" + tile, "tiles/cavern/" + tile + ".png");
        }
        GameApp.addSpriteSheet("cvTorch", "tiles/cavern/wall_torch_anim_sheet.png", 16, 16);
        GameApp.addTexture("lvlBackground", "Textures/level1.png", Texture.TextureFilter.Linear);
        addPixelTexture("cr_gate_closed", "tiles/crystal/doors/arch_gate.png");
        addPixelTexture("cr_gate_open", "tiles/crystal/doors/arch_open.png");
    }

    private static void addPixelTexture(String name, String path) {
        GameApp.addTexture(name, path, Texture.TextureFilter.Nearest);
    }

    @Override
    public void hide() {
        PlayerAssets.dispose();
        Monster.disposeAssets();
        for (String tile : CRYSTAL_TILES) {
            GameApp.disposeTexture("cr_" + tile);
        }
        for (String object : CRYSTAL_OBJECTS) {
            GameApp.disposeTexture("cr_" + object);
        }
        for (String tile : CAVERN_TILES) {
            GameApp.disposeTexture("cv_" + tile);
        }
        GameApp.disposeSpritesheet("cvTorch");
        GameApp.disposeTexture("lvlBackground");
        GameApp.disposeTexture("cr_gate_closed");
        GameApp.disposeTexture("cr_gate_open");
        GameApp.disposeFont("lvlSmall");
        GameApp.disposeFont("lvlMid");
        GameApp.disposeFont("lvlBig");
        GameApp.disposeFont("pauseMenuFont");
        GameApp.disposeFont("pauseTitleFont");
    }

    // ---------------- game loop ----------------

    @Override
    public void render(float delta) {
        super.render(delta);
        delta = Math.min(delta, 1f / 30f);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE) && completeTime < 0f
                && (player1.getHealth() > 0 || player2.getHealth() > 0)) {
            pauseMenu.toggle(getWorldHeight());
        }

        pauseMenu.update(delta);
        if (!pauseMenu.isPaused() && pauseMenu.getOverlayAlpha() <= 0.01f) {
            if (updateGame(delta)) {
                return;
            }
        }

        drawWorld();
        drawEntities();
        drawForeground();
        drawHud();

        if (pauseMenu.getOverlayAlpha() > 0.01f) {
            PauseMenu.Action action = pauseMenu.render(delta, cameraX, getWorldHeight() / 2f,
                    getWorldWidth(), getWorldHeight(), getMouseX(), getMouseY());
            switch (action) {
                case RESTART -> GameApp.switchScreen("Level1");
                case MAIN_MENU -> GameApp.switchScreen("MainMenuScreen");
                case EXIT -> Gdx.app.exit();
                default -> { }
            }
        }
    }

    /** @return true als er naar een ander scherm is gewisseld */
    private boolean updateGame(float delta) {
        levelTime += delta;
        bannerTime = Math.max(0f, bannerTime - delta);

        for (Player player : players) {
            player.update(delta, terrain, platforms, LEVEL_WIDTH);
            player.updateArrows(delta, LEVEL_WIDTH);
            // pijlen stoppen tegen rotswanden
            for (Player.Arrow arrow : new ArrayList<>(player.getArrows())) {
                if (arrow.getY() < groundAt(arrow.getX())) {
                    player.consumeArrow(arrow);
                }
            }
        }
        if (player1.consumeHealRequest()) {
            player2.receiveHeal(Player.HEAL_AMOUNT);
        }
        if (player2.consumeHealRequest()) {
            player1.receiveHeal(Player.HEAL_AMOUNT);
        }

        updateCamera(delta);
        float viewLeft = cameraX - getWorldWidth() / 2f;
        float viewRight = cameraX + getWorldWidth() / 2f;
        float maxPlayerX = isGateOpen() ? LEVEL_WIDTH : GATE_X - 90f;
        for (Player player : players) {
            player.clampX(viewLeft + VIEW_MARGIN, Math.min(viewRight - VIEW_MARGIN, maxPlayerX));
        }
        updateSpikes();

        updateWaves(delta);
        updateMonsters(delta, viewLeft, viewRight);
        handlePlayerAttacks();
        if (player1.consumeBarrageRequest()) {
            startBarrage(player1);
        }
        if (player2.consumeBarrageRequest()) {
            startBarrage(player2);
        }
        updateBarrage(delta);
        updateFloatingTexts(delta);
        updateSparkles(delta, viewLeft);

        if (gateOpenTime >= 0f) {
            gateOpenTime += delta;
        }
        if (completeTime < 0f && isGateOpen()) {
            for (Player player : players) {
                if (player.getHealth() > 0 && player.getX() >= GATE_X) {
                    completeTime = 0f;
                    showBanner("LEVEL COMPLETE", "You escaped the Crystal Dungeon");
                }
            }
        }
        if (completeTime >= 0f) {
            completeTime += delta;
            if (completeTime >= 3f) {
                GameApp.switchScreen("Level2");
                return true;
            }
        }

        if (player1.getHealth() == 0 && player2.getHealth() == 0
                && player1.isDeathAnimationFinished() && player2.isDeathAnimationFinished()) {
            Deathscreen.retryScreen = "Level1";
            GameApp.switchScreen("DeathScreen");
            return true;
        }
        return false;
    }

    /** In een kuil gevallen: au, en terug naar de laatste veilige plek. */
    private void updateSpikes() {
        for (int i = 0; i < players.length; i++) {
            Player player = players[i];
            float x = player.getX();
            float ground = groundHeight(x - 18f, x + 18f);
            boolean onGround = Math.abs(player.getFeetY() - ground) < 1f;
            if (onGround && ground > PIT_HEIGHT * TILE) {
                lastSafeX[i] = x;
            }
            if (player.getHealth() > 0 && ground <= PIT_HEIGHT * TILE
                    && player.getFeetY() <= PIT_HEIGHT * TILE + 6f) {
                player.hurtByHazard(SPIKE_DAMAGE);
                player.placeAt(lastSafeX[i], groundAt(lastSafeX[i]));
                addFloatingText("-" + SPIKE_DAMAGE, "red-400", lastSafeX[i], groundAt(lastSafeX[i]) + 90f);
            }
        }
    }

    private boolean isGateOpen() {
        return gateOpenTime >= GATE_OPEN_DURATION;
    }

    private void updateCamera(float delta) {
        float half = getWorldWidth() / 2f;
        float sum = 0f;
        int count = 0;
        for (Player player : players) {
            if (player.getHealth() > 0) {
                sum += player.getX();
                count++;
            }
        }
        float followX = count > 0 ? sum / count : cameraX;

        if (activeWave == null && wavesCleared < waves.length && count > 0
                && followX >= waves[wavesCleared].triggerX - 40f) {
            startWave(waves[wavesCleared]);
        }

        float targetX = activeWave != null ? activeWave.centerX : followX;
        targetX = MathUtils.clamp(targetX, half, LEVEL_WIDTH - half);
        float speed = activeWave != null ? 5f : 9f;
        cameraX += (targetX - cameraX) * Math.min(1f, delta * speed);
        getWorldCamera().position.set(cameraX, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();
    }

    // ---------------- waves ----------------

    private void startWave(Wave wave) {
        activeWave = wave;
        wave.spawnTimer = FIRST_SPAWN_DELAY;
        showBanner("WAVE " + (wavesCleared + 1) + " / " + waves.length,
                wavesCleared == waves.length - 1 ? "Defeat the gate guards!" : "Defeat all enemies");
    }

    private void updateWaves(float delta) {
        if (activeWave == null) {
            return;
        }
        Wave wave = activeWave;
        if (wave.spawned < wave.spawns.length && wave.aliveCount() < wave.maxAlive) {
            wave.spawnTimer -= delta;
            if (wave.spawnTimer <= 0f) {
                spawn(wave, wave.spawns[wave.spawned]);
                wave.spawned++;
                wave.spawnTimer = SPAWN_INTERVAL;
            }
        }
        if (wave.isCleared()) {
            wavesCleared++;
            activeWave = null;
            rewardWaveClear();
            if (wavesCleared == waves.length) {
                gateOpenTime = 0f;
                showBanner("THE GATE IS OPEN", "Walk through the gate to finish the level");
            } else {
                showBanner("WAVE CLEARED", "Keep going right");
            }
        }
    }

    private void spawn(Wave wave, Spawn spawn) {
        float half = getWorldWidth() / 2f;
        float x;
        if (spawn.fromRight) {
            x = wave.rightSpawnX > 0f ? wave.rightSpawnX : wave.centerX + half + 40f;
        } else {
            x = wave.centerX - half - 40f;
        }
        x = MathUtils.clamp(x, 30f, LEVEL_WIDTH - 30f);
        Monster monster = new Monster(spawn.kind, x, wave.groundY);
        wave.members.add(monster);
        monsters.add(monster);
    }

    private void rewardWaveClear() {
        for (int i = 0; i < players.length; i++) {
            Player player = players[i];
            Player partner = players[1 - i];
            if (player.getHealth() <= 0 && partner.getHealth() > 0) {
                float reviveX = partner.getX();
                player.revive(reviveX, groundAt(reviveX), REVIVE_HEALTH);
                lastSafeX[i] = reviveX;
                addFloatingText("REVIVED", "green-300", reviveX, groundAt(reviveX) + 120f);
            } else if (player.getHealth() > 0) {
                player.receiveHeal(WAVE_CLEAR_HEAL);
            }
        }
    }

    // ---------------- vijanden ----------------

    private void updateMonsters(float delta, float viewLeft, float viewRight) {
        for (Monster monster : monsters) {
            monster.update(delta, players, enemyArrows);
            monster.clampX(30f, LEVEL_WIDTH - 30f);
            if (!monster.isStationed()) {
                monster.keepInside(viewLeft + 30f, viewRight - 30f);
            }
        }
        for (int i = 0; i < monsters.size(); i++) {
            for (int j = i + 1; j < monsters.size(); j++) {
                monsters.get(i).separateFrom(monsters.get(j));
            }
        }
        monsters.removeIf(Monster::isRemovable);

        Iterator<Monster.Projectile> arrows = enemyArrows.iterator();
        while (arrows.hasNext()) {
            Monster.Projectile arrow = arrows.next();
            arrow.update(delta, players, viewLeft - 100f, viewRight + 100f);
            if (!arrow.isAlive() || arrow.getY() < groundAt(arrow.getX())) {
                arrows.remove();
            }
        }
    }

    private void handlePlayerAttacks() {
        for (Player player : players) {
            for (Monster monster : monsters) {
                if (!monster.isAlive()) {
                    continue;
                }
                if (player.getHealth() > 0
                        && Math.abs(monster.getBodyY() - (player.getFeetY() + 16f)) <= 75f) {
                    int damage = player.tryMeleeHit(monster, monster.getX());
                    if (damage > 0) {
                        boolean bash = player.isShieldBashing();
                        hitMonster(monster, damage, monster.getX() < player.getX() ? -1f : 1f,
                                bash || damage >= 25, bash ? SHIELD_BASH_STUN_TIME : 0f);
                    }
                }
                for (Player.Arrow arrow : new ArrayList<>(player.getArrows())) {
                    float dx = monster.getX() - arrow.getX();
                    boolean incoming = Math.signum(dx) == Math.signum(arrow.getVelocityX());
                    if (incoming && Math.abs(dx) < 200f
                            && Math.abs(arrow.getY() - monster.getBodyY()) <= 40f) {
                        monster.considerBlock(arrow.getX());
                    }
                    if (!arrow.hasHit(monster)
                            && Math.abs(dx) <= monster.getHitHalfWidth()
                            && Math.abs(arrow.getY() - monster.getBodyY()) <= 40f) {
                        hitMonster(monster, arrow.isPiercing() ? 25 : 15,
                                Math.signum(arrow.getVelocityX()), false, 0f);
                        if (arrow.registerHit(monster)) {
                            player.consumeArrow(arrow);
                            break;
                        }
                    }
                }
            }
        }
    }

    private void hitMonster(Monster monster, int damage, float direction, boolean guardBreak, float stunTime) {
        int dealt = monster.takeDamage(damage, direction, guardBreak);
        if (dealt > 0) {
            addFloatingText(String.valueOf(dealt), "amber-200", monster.getX(), monster.getTopY());
            if (stunTime > 0f) {
                monster.stun(stunTime);
            }
        } else if (monster.isAlive()) {
            addFloatingText("BLOCK", "sky-300", monster.getX(), monster.getTopY());
        }
    }

    private void startBarrage(Player caster) {
        Monster target = null;
        for (Monster monster : monsters) {
            if (monster.isAlive() && Math.abs(monster.getX() - caster.getX()) < 900f
                    && (target == null
                    || Math.abs(monster.getX() - caster.getX()) < Math.abs(target.getX() - caster.getX()))) {
                target = monster;
            }
        }
        if (target == null) {
            return;
        }
        barrageX = target.getX();
        barrageY = target.isFlying() ? target.getSpriteY() : target.getSpriteY() + 10f;
        barrageTime = 0f;
        barrageHit = false;
    }

    private void updateBarrage(float delta) {
        if (barrageTime < 0f) {
            return;
        }
        barrageTime += delta;
        if (!barrageHit && barrageTime >= 4 * BARRAGE_FRAME_TIME) {
            barrageHit = true;
            for (Monster monster : new ArrayList<>(monsters)) {
                if (monster.isAlive() && Math.abs(monster.getX() - barrageX) <= BARRAGE_RADIUS
                        && Math.abs(monster.getBodyY() - barrageY) <= 120f) {
                    hitMonster(monster, BARRAGE_DAMAGE, 0f, false, 0f);
                }
            }
        }
        if (barrageTime >= 14 * BARRAGE_FRAME_TIME) {
            barrageTime = -1f;
        }
    }

    // ---------------- teksten en effecten ----------------

    private void showBanner(String text, String subText) {
        bannerText = text;
        bannerSubText = subText;
        bannerTime = 2.8f;
    }

    private void addFloatingText(String text, String color, float x, float y) {
        floatingTexts.add(new FloatingText(text, color, x + MathUtils.random(-12f, 12f), y));
    }

    private void updateFloatingTexts(float delta) {
        Iterator<FloatingText> iterator = floatingTexts.iterator();
        while (iterator.hasNext()) {
            FloatingText text = iterator.next();
            text.time += delta;
            text.y += 50f * delta;
            if (text.time > 0.9f) {
                iterator.remove();
            }
        }
    }

    private void updateSparkles(float delta, float viewLeft) {
        if (sparkles.size() < 45 && MathUtils.random() < delta * 14f) {
            float x = viewLeft + MathUtils.random(getWorldWidth());
            sparkles.add(new Sparkle(x, groundAt(x) + MathUtils.random(10f, 260f),
                    MathUtils.random(12f, 30f), MathUtils.random(2.5f, 5f), MathUtils.randomBoolean(0.35f)));
        }
        Iterator<Sparkle> iterator = sparkles.iterator();
        while (iterator.hasNext()) {
            Sparkle sparkle = iterator.next();
            sparkle.time += delta;
            sparkle.y += sparkle.speed * delta;
            sparkle.x += MathUtils.sin(sparkle.time * 2f + sparkle.speed) * 8f * delta;
            if (sparkle.time >= sparkle.life) {
                iterator.remove();
            }
        }
    }

    // ---------------- tekenen: wereld ----------------

    private static int hash(int x, int y) {
        int h = x * 73856093 ^ y * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return h & 0x7fffffff;
    }

    private void drawWorld() {
        float viewLeft = cameraX - getWorldWidth() / 2f;
        float viewRight = viewLeft + getWorldWidth();
        int firstColumn = Math.max(0, (int) Math.floor(viewLeft / TILE) - 1);
        int lastColumn = Math.min(COLUMNS - 1, (int) Math.ceil(viewRight / TILE) + 1);

        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();

        // 1. één doorlopend achtergrondplaatje
        GameApp.getSpriteBatch().setColor(BACKGROUND_TINT);
        LevelBackground.draw("lvlBackground", viewLeft, LEVEL_WIDTH, BACKGROUND_BOTTOM,
                getWorldWidth(), getWorldHeight());

        // 2. stenen pilaren (van de grond tot het plafond) met fakkels
        GameApp.getSpriteBatch().setColor(PILLAR_TINT);
        for (float x : pillars) {
            if (x < viewLeft - TILE || x > viewRight + TILE) {
                continue;
            }
            float top = ceilingBottom(x);
            for (float y = groundAt(x); y < top; y += TILE) {
                GameApp.drawTexture("cv_stone_pillar", x - TILE / 2f, y, TILE, TILE);
            }
        }
        GameApp.getSpriteBatch().setColor(BACKDROP_TINT);
        for (Decor item : decor) {
            if (item.background) {
                drawDecor(item, viewLeft, viewRight);
            }
        }
        GameApp.getSpriteBatch().setColor(Color.WHITE);
        int torchFrame = (int) (levelTime / 0.1f) % 6;
        for (float x : pillars) {
            if (x > viewLeft - TILE && x < viewRight + TILE) {
                GameApp.drawSpritesheetFrame("cvTorch", 0, (torchFrame + (int) x) % 6,
                        x - TILE / 2f, groundAt(x) + 200f, TILE, TILE);
            }
        }
        GameApp.endSpriteRendering();

        // 3. gloed (fakkels, kristallen) en de donkere gang achter de poort
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        float gateGround = groundAt(GATE_X);
        GameApp.drawRect(GATE_X - 8 * GATE_SCALE, gateGround, 16 * GATE_SCALE, 22 * GATE_SCALE, "black");
        GameApp.endShapeRendering();
        GameApp.disableTransparency();

        // 4. poort, grond, platforms en decoratie op de grond
        GameApp.startSpriteRendering();
        drawGate(gateGround);
        for (int column = firstColumn; column <= lastColumn; column++) {
            drawGroundColumn(column);
        }
        for (int i = 0; i < platforms.length; i++) {
            drawPlatform(i, viewLeft, viewRight);
        }
        for (Decor item : decor) {
            if (!item.background) {
                drawDecor(item, viewLeft, viewRight);
            }
        }
        GameApp.endSpriteRendering();
    }

    private void drawGroundColumn(int column) {
        int height = heights[column];
        float x = column * TILE;
        // diepe lagen worden steeds donkerder
        for (int row = 0; row < height - 1; row++) {
            float shade = 0.45f + 0.35f * row / Math.max(1, height - 1);
            GameApp.getSpriteBatch().setColor(shade, shade, shade + 0.08f, 1f);
            GameApp.drawTexture("cr_" + CRYSTAL_TILES[hash(column, row) % CRYSTAL_TILES.length],
                    x, row * TILE, TILE, TILE);
        }
        GameApp.getSpriteBatch().setColor(Color.WHITE);
        int h = hash(column, 7) % 20;
        String top = h == 0 ? "cv_mossy_brick" : (h < 8 ? "cv_stone_cracked" : "cv_stone_brick");
        float topY = (height - 1) * TILE;
        GameApp.drawTexture(top, x, topY, TILE, TILE);
        // rand bovenop (onderste 7 pixelrijen van het plaatje zijn gevuld)
        GameApp.drawTexture("cv_stone_floor_edge", x, height * TILE - 7 * PIXEL, TILE, TILE);

        if (height == PIT_HEIGHT) {
            GameApp.drawTexture("cv_spike_trap", x, height * TILE, TILE, TILE);
        } else if (hash(column, 3) % 7 == 0 && heights[Math.max(0, column - 1)] != PIT_HEIGHT
                && heights[Math.min(COLUMNS - 1, column + 1)] != PIT_HEIGHT) {
            // kleine kristalletjes op de rand
            String crystal = hash(column, 5) % 2 == 0 ? "cv_crystal_blue" : "cv_crystal_purple";
            GameApp.drawTexture(crystal, x + hash(column, 9) % 16, height * TILE, TILE, TILE);
        }
    }

    private void drawPlatform(int index, float viewLeft, float viewRight) {
        float x = platformX[index];
        int tiles = platformTiles[index];
        if (x > viewRight || x + tiles * TILE < viewLeft) {
            return;
        }
        float surface = platformSurface[index];
        if (tiles == 1) {
            // los kristalstapje: loopvlak op pixelrij 3 van boven
            GameApp.drawTexture("cv_platform_crystal_underside", x, surface - 13 * PIXEL, TILE, TILE);
            return;
        }
        // links/rechts beginnen op rij 3, het midden op rij 4: alles op hetzelfde loopvlak (rij 4)
        float imageY = surface - 12 * PIXEL;
        for (int i = 0; i < tiles; i++) {
            String tile = i == 0 ? "cv_platform_left" : (i == tiles - 1 ? "cv_platform_right" : "cv_platform_middle");
            GameApp.drawTexture(tile, x + i * TILE, imageY, TILE, TILE);
        }
    }

    private void drawDecor(Decor item, float viewLeft, float viewRight) {
        float width = GameApp.getTextureWidth(item.texture) * item.scale;
        float height = GameApp.getTextureHeight(item.texture) * item.scale;
        if (item.x + width < viewLeft || item.x > viewRight) {
            return;
        }
        GameApp.drawTexture(item.texture, item.x, item.y, width, height);
    }

    private void drawGate(float gateGround) {
        float width = 32 * GATE_SCALE;
        float height = 48 * GATE_SCALE;
        float x = GATE_X - width / 2f;
        float y = gateGround - 3 * GATE_SCALE;   // onderste 3 rijen van het plaatje zijn leeg
        if (gateOpenTime < 0f) {
            GameApp.drawTexture("cr_gate_closed", x, y, width, height);
            return;
        }
        float t = Math.min(1f, gateOpenTime / GATE_OPEN_DURATION);
        float shake = t < 1f ? MathUtils.random(-2f, 2f) : 0f;
        GameApp.drawTexture("cr_gate_open", x, y, width, height);
        if (t < 1f) {
            GameApp.getSpriteBatch().setColor(1f, 1f, 1f, 1f - t);
            GameApp.drawTexture("cr_gate_closed", x + shake, y + t * 40f, width, height);
            GameApp.getSpriteBatch().setColor(Color.WHITE);
        }
    }

    /** Plafond met hangende kristallen en wortels, voor alles langs; plus glinsters. */
    private void drawForeground() {
        float viewLeft = cameraX - getWorldWidth() / 2f;
        float viewRight = viewLeft + getWorldWidth();
        int firstColumn = Math.max(0, (int) Math.floor(viewLeft / TILE) - 2);
        int lastColumn = Math.min(COLUMNS - 1, (int) Math.ceil(viewRight / TILE) + 1);

        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        for (Sparkle sparkle : sparkles) {
            float fade = Math.min(1f, Math.min(sparkle.time / 0.5f, (sparkle.life - sparkle.time) / 0.8f));
            float twinkle = 0.6f + 0.4f * MathUtils.sin(sparkle.time * 8f + sparkle.x);
            if (sparkle.purple) {
                sparkleColor.set(0.8f, 0.6f, 1f, fade * twinkle * 0.8f);
            } else {
                sparkleColor.set(0.6f, 0.9f, 1f, fade * twinkle * 0.8f);
            }
            GameApp.drawRect(sparkle.x, sparkle.y, 3f, 3f, sparkleColor);
        }
        GameApp.endShapeRendering();
        GameApp.disableTransparency();

        GameApp.startSpriteRendering();
        for (int column = firstColumn; column <= lastColumn; column++) {
            float x = column * TILE;
            int thickness = ceiling[column];
            float bottom = getWorldHeight() - thickness * TILE;
            GameApp.getSpriteBatch().setColor(CEILING_TINT);
            for (int row = 0; row < thickness; row++) {
                String tile = row == 0 ? (hash(column, 13) % 3 == 0 ? "cv_stone_cracked" : "cv_stone_rock")
                        : "cv_stone_rock";
                GameApp.drawTexture(tile, x, bottom + row * TILE, TILE, TILE);
            }
            GameApp.getSpriteBatch().setColor(Color.WHITE);
            if (hash(column, 11) % 9 == 0) {
                // hangende kristallen (ondersteboven, 2x vergroot): bovenste 3 rijen zijn na het spiegelen leeg
                float scale = 2f;
                GameApp.drawTexture("cr_crystals", x, bottom - 32 * scale + 5 * scale, 48 * scale, 32 * scale,
                        0f, false, true);
            } else if (hash(column, 17) % 5 == 0) {
                GameApp.drawTexture("cv_hanging_vines", x, bottom - TILE + PIXEL, TILE, TILE);
            }
        }
        GameApp.endSpriteRendering();
    }

    // ---------------- tekenen: spelers en vijanden ----------------

    private void drawEntities() {
        GameApp.startSpriteRendering();
        for (Monster monster : monsters) {
            monster.draw();
        }
        for (Monster.Projectile arrow : enemyArrows) {
            GameApp.drawTextureCentered("mArrow", arrow.getX(), arrow.getY(), 64f, 64f, 0f,
                    arrow.getVelocityX() < 0f, false);
        }
        if (barrageTime >= 0f) {
            int frame = Math.min((int) (barrageTime / BARRAGE_FRAME_TIME), 13);
            GameApp.drawSpritesheetFrameCentered("archerBarrage", 0, frame, barrageX, barrageY,
                    Player.SPRITE_SIZE, Player.SPRITE_SIZE, 0f, false, false);
        }
        drawPlayer(player1);
        drawPlayer(player2);
        for (FloatingText text : floatingTexts) {
            textColor.set(GameApp.getColor(text.color));
            textColor.a = 1f - text.time / 0.9f;
            GameApp.drawTextCentered("lvlSmall", text.text, text.x, text.y, textColor);
        }
        GameApp.endSpriteRendering();
    }

    private void drawPlayer(Player player) {
        GameApp.drawSpritesheetFrameCentered(player.getAnimationSpritesheet(), 0, player.getAnimationFrame(),
                player.getX(), player.getSpriteY(), Player.SPRITE_SIZE, Player.SPRITE_SIZE,
                0f, player.isFacingLeft(), false);
        for (Player.Arrow arrow : player.getArrows()) {
            GameApp.drawTextureCentered("piercingArrow", arrow.getX(), arrow.getY(),
                    arrow.isPiercing() ? 82f : 64f, arrow.isPiercing() ? 30f : 24f,
                    arrow.getVelocityX() < 0f ? 180f : 0f, false, false);
        }
        if (player.hasHealEffect()) {
            GameApp.drawSpritesheetFrameCentered("healPotion", 0, player.getHealPotionFrame(),
                    player.getX(), player.getSpriteY(), Player.SPRITE_SIZE, Player.SPRITE_SIZE, 0f, false, false);
            if (player.hasHealGlow()) {
                GameApp.drawSpritesheetFrameCentered("healGlow", 0, player.getHealGlowFrame(),
                        player.getX(), player.getSpriteY(), Player.SPRITE_SIZE, Player.SPRITE_SIZE, 0f, false, false);
            }
        }
        if (player.hasStunStars()) {
            GameApp.drawSpritesheetFrameCentered("stunStars", 0, player.getStunStarsFrame(),
                    player.getX(), player.getSpriteY() + 50f, Player.SPRITE_SIZE, Player.SPRITE_SIZE, 0f, false, false);
        }
    }

    // ---------------- tekenen: HUD ----------------

    private void drawHud() {
        float left = cameraX - getWorldWidth() / 2f;
        float right = left + getWorldWidth();
        float top = getWorldHeight();
        float barY = top - HEALTH_BAR_MARGIN - HEALTH_BAR_HEIGHT;
        float p1BarX = left + HEALTH_BAR_MARGIN;
        float p2BarX = right - HEALTH_BAR_MARGIN - HEALTH_BAR_WIDTH;
        float progressX = cameraX - 200f;
        float progressY = top - 88f;

        Monster boss = findEngagedBeast(left, right);

        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        drawBar(p1BarX, barY, HEALTH_BAR_WIDTH, HEALTH_BAR_HEIGHT,
                (float) player1.getHealth() / player1.getMaxHealth(), "green-500");
        drawBar(p2BarX, barY, HEALTH_BAR_WIDTH, HEALTH_BAR_HEIGHT,
                (float) player2.getHealth() / player2.getMaxHealth(), "sky-500");
        for (Monster monster : monsters) {
            if (monster.isAlive() && monster.isEngaged() && !monster.isStationed()) {
                drawBar(monster.getX() - 35f, monster.getTopY(), 70f, 8f,
                        (float) monster.getHealth() / monster.getMaxHealth(), "red-500");
            }
        }
        if (boss != null) {
            drawBar(cameraX - 250f, top - 150f, 500f, 18f,
                    (float) boss.getHealth() / boss.getMaxHealth(), "purple-500");
        }
        GameApp.drawRect(progressX, progressY, 400f, 4f, "slate-600");
        float gateMarker = progressX + 400f * GATE_X / LEVEL_WIDTH;
        GameApp.drawRect(gateMarker - 4f, progressY - 6f, 8f, 16f, isGateOpen() ? "green-400" : "amber-400");
        for (Wave wave : waves) {
            float waveMarker = progressX + 400f * wave.centerX / LEVEL_WIDTH;
            GameApp.drawRect(waveMarker - 2f, progressY - 3f, 4f, 10f, "red-400");
        }
        GameApp.drawCircle(progressX + 400f * player1.getX() / LEVEL_WIDTH, progressY + 2f, 6f, "green-400");
        GameApp.drawCircle(progressX + 400f * player2.getX() / LEVEL_WIDTH, progressY + 2f, 6f, "sky-400");
        float fade = Math.max(0f, 1f - levelTime / 0.8f);
        if (completeTime >= 0f) {
            fade = Math.max(fade, Math.min(1f, (completeTime - 1.2f) / 1.5f));
        }
        if (fade > 0f) {
            overlayColor.set(0f, 0f, 0f, fade);
            GameApp.drawRect(left, 0f, getWorldWidth(), getWorldHeight(), overlayColor);
        }
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        GameApp.drawText("lvlSmall", "KNIGHT  " + player1.getHealth() + " / " + player1.getMaxHealth()
                + (player1.getHealth() <= 0 ? "   (revives after the wave)" : ""), p1BarX, barY - 8f, "white");
        GameApp.drawText("lvlSmall", "ARCHER  " + player2.getHealth() + " / " + player2.getMaxHealth()
                + (player2.getHealth() <= 0 ? "   (revives after the wave)" : ""), p2BarX, barY - 8f, "white");
        GameApp.drawTextCentered("lvlSmall", objectiveText(), cameraX, top - 40f, "amber-200");
        GameApp.drawTextCentered("lvlSmall", "GATE", gateMarker, progressY + 22f, "white");
        if (boss != null) {
            GameApp.drawTextCentered("lvlSmall", boss.getName().toUpperCase(), cameraX, top - 118f, "purple-200");
        }
        if (levelTime < 12f) {
            textColor.set(Color.WHITE);
            textColor.a = Math.min(1f, (12f - levelTime) / 2f);
            GameApp.drawText("lvlSmall",
                    "P1 KNIGHT: A/D move  W jump  SPACE attack  B heavy  C/V abilities  S block  L-SHIFT dash  Q heal",
                    left + 20f, 52f, textColor);
            GameApp.drawText("lvlSmall",
                    "P2 ARCHER: ARROWS move/jump  NUM1 shoot  NUM2 heavy  NUM3/NUM6 abilities  NUM-ENTER dash  NUM-. heal",
                    left + 20f, 26f, textColor);
        }
        if (bannerTime > 0f) {
            float alpha = Math.min(1f, Math.min(bannerTime / 0.5f, (2.8f - bannerTime) / 0.3f));
            textColor.set(Color.WHITE);
            textColor.a = alpha;
            GameApp.drawTextCentered("lvlBig", bannerText, cameraX, 470f, textColor);
            textColor.set(GameApp.getColor("amber-200"));
            textColor.a = alpha;
            GameApp.drawTextCentered("lvlMid", bannerSubText, cameraX, 410f, textColor);
        }
        GameApp.endSpriteRendering();
        GameApp.disableTransparency();
    }

    private void drawBar(float x, float y, float width, float height, float fraction, String color) {
        GameApp.drawRect(x, y, width, height, "slate-950");
        GameApp.drawRect(x + 2f, y + 2f, Math.max(0f, (width - 4f) * fraction), height - 4f, color);
    }

    private Monster findEngagedBeast(float viewLeft, float viewRight) {
        for (Monster monster : monsters) {
            if (monster.isStationed() && monster.isAlive() && monster.isEngaged()
                    && monster.getX() > viewLeft && monster.getX() < viewRight) {
                return monster;
            }
        }
        return null;
    }

    private String objectiveText() {
        if (completeTime >= 0f) {
            return "Level complete!";
        }
        if (activeWave != null) {
            return "WAVE " + (wavesCleared + 1) + " / " + waves.length
                    + "   -   enemies left: " + activeWave.remaining();
        }
        if (isGateOpen()) {
            return "The gate is open - walk through it!";
        }
        if (gateOpenTime >= 0f) {
            return "The gate is opening...";
        }
        return "Fight your way to the gate   (waves cleared: " + wavesCleared + " / " + waves.length + ")";
    }
}
