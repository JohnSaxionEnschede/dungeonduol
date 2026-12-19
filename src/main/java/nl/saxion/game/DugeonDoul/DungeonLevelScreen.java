package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.game.network.NetClient;
import nl.saxion.game.network.OnlineSession;
import nl.saxion.game.yourgamename.CharacterCatalog;
import nl.saxion.game.yourgamename.Sfx;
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
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Gedeelde logica van alle levels: een side-scroller van links naar rechts met trappen, plateaus en
 * kuilen met gevaren. Elk level heeft 2 waves (tijdens een wave gaat de arena op slot), bewakers met een
 * eigen gebied en aan het eind een poort die na de laatste wave opengaat.
 * <p>
 * De indeling van een level staat in {@link LevelData}, het uiterlijk in {@link LevelTheme}.
 */
public abstract class DungeonLevelScreen extends ScalableGameScreen {

    // ---------------- afmetingen ----------------
    static final float TILE = 48f;                 // 16px tiles, 3x vergroot
    static final float PIXEL = 3f;
    private static final float GATE_SCALE = 6f;
    private static final float GATE_OPEN_DURATION = 1.2f;
    private static final float VIEW_MARGIN = 40f;
    private static final float BACKGROUND_BOTTOM = TILE;
    static final int PIT_HEIGHT = 1;                            // kuilen: 1 tegel hoog, met gevaren
    private static final int SPIKE_DAMAGE = 15;
    private static final float RESULTS_AFTER = 1.5f;       // na het poortje

    // ---------------- waves en spelers ----------------
    private static final float SPAWN_INTERVAL = 0.9f;
    private static final float FIRST_SPAWN_DELAY = 0.6f;
    private static final int EXTRA_ALIVE = 1;          // meer druk: een vijand extra tegelijk
    private static final int CHEST_COINS = 8;
    private static final int REVIVE_HEALTH = 50;
    private static final int WAVE_CLEAR_HEAL = 20;
    private static final float SHIELD_BASH_STUN_TIME = 1.0f;
    private static final float BARRAGE_FRAME_TIME = 0.07f;
    private static final int BARRAGE_DAMAGE = 30;
    private static final float BARRAGE_RADIUS = 120f;
    private static final float HEALTH_BAR_WIDTH = 300f;
    private static final float HEALTH_BAR_HEIGHT = 24f;
    private static final float HEALTH_BAR_MARGIN = 35f;
    private static final Color OUTLINE = new Color(0.04f, 0.03f, 0.04f, 1f);
    private static final Color STONE = new Color(0.34f, 0.31f, 0.33f, 1f);
    private static final Color STONE_LIGHT = new Color(0.55f, 0.51f, 0.50f, 1f);
    private static final Color STONE_DARK = new Color(0.20f, 0.18f, 0.20f, 1f);
    private static final Color IRON = new Color(0.27f, 0.25f, 0.29f, 1f);
    private static final Color BRONZE = new Color(0.80f, 0.60f, 0.28f, 1f);
    private static final Color RECESS = new Color(0.11f, 0.07f, 0.08f, 1f);
    private static final Color KNIGHT_HEALTH = new Color(0.20f, 0.58f, 0.27f, 1f);
    private static final Color ARCHER_HEALTH = new Color(0.17f, 0.45f, 0.70f, 1f);
    private static final Color BOSS_HEALTH = new Color(0.66f, 0.13f, 0.16f, 1f);
    /** Kleur van de levensbalk per spelernummer (P1 t/m P4). */
    private static final Color[] SLOT_HEALTH = {KNIGHT_HEALTH, ARCHER_HEALTH,
            new Color(0.70f, 0.24f, 0.22f, 1f), new Color(0.80f, 0.58f, 0.16f, 1f)};
    private static final String[] SLOT_COLOR = {"green-400", "sky-400", "red-400", "amber-400"};
    private static final String[] SLOT_RESULT_COLOR = {"green-500", "sky-500", "red-500", "amber-500"};
    private static final float PLAYER_SEND_INTERVAL = 1f / 30f;
    private static final float WORLD_SEND_INTERVAL = 1f / 20f;
    private final Color barShade = new Color();
    private final Color brickColor = new Color();
    private final Color panelColor = new Color();
    private final Color grimeColor = new Color();

    /**
     * Offline: de karakters van speler 1 (WASD) en speler 2 (pijltjes).
     * Het karakterscherm (KarakterScreen) zet hier de keuze neer.
     */
    public static final String[] localCharacters = {"knight", "archer"};

    // ---------------- kleine hulpklassen ----------------

    static final class Spawn {
        final Monster.Kind kind;
        final boolean fromRight;

        Spawn(Monster.Kind kind, boolean fromRight) {
            this.kind = kind;
            this.fromRight = fromRight;
        }
    }

    static final class Wave {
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
            this.maxAlive = maxAlive + EXTRA_ALIVE;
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

    /** Vijand die van de rechterkant binnenkomt. */
    static Spawn right(Monster.Kind kind) {
        return new Spawn(kind, true);
    }

    /** Vijand die van de linkerkant binnenkomt. */
    static Spawn left(Monster.Kind kind) {
        return new Spawn(kind, false);
    }

    /** Decoratie die op de grond staat; de hoogte wordt uit het terrein gehaald. */
    static final class Decor {
        final String texture;
        final float x;
        final float scale;
        final boolean background;
        final float stackOffset;   // bovenop iets anders (bv. kist op kist)
        float y;
        float drawX;               // x na het zoeken van vlakke grond
        boolean hidden;            // nergens een vlakke plek
        boolean opened;            // alleen voor kisten

        Decor(String texture, float x, float scale, boolean background, float stackOffset) {
            this.texture = texture;
            this.x = x;
            this.scale = scale;
            this.background = background;
            this.stackOffset = stackOffset;
        }
    }

    /** Alles wat per level verschilt. */
    static final class LevelData {
        String screenName;         // naam in GameApp
        String nextScreen;
        int number;
        String name;
        String background;
        LevelTheme theme;
        boolean skipKey;           // F = meteen naar het volgende level
        int columns;
        /** De grond: {eerste kolom, kolom erna, hoogte in tegels}. Een kolom is 48px. */
        int[][] terrain;
        /** Zwevende platforms: {x, aantal tegels, hoogte van het loopvlak boven de grond eronder}. */
        float[][] platforms;
        float[] pillars;
        final List<Decor> decor = new ArrayList<>();
        /** Bewakers met een eigen gebied. */
        final List<Beast> beasts = new ArrayList<>();
        /** Maakt elke keer nieuwe waves (een wave houdt zijn eigen stand bij). */
        Supplier<Wave[]> waves;

        float width() {
            return columns * TILE;
        }

        /** Midden van de poort. */
        float gateX() {
            return width() - 264f;
        }

        void decor(String texture, float scale, float... positions) {
            for (float x : positions) {
                decor.add(new Decor(texture, x, scale, false, 0f));
            }
        }

        void backdrop(String texture, float scale, float... positions) {
            for (float x : positions) {
                decor.add(new Decor(texture, x, scale, true, 0f));
            }
        }
    }

    static final class Beast {
        final Monster.Kind kind;
        final float left;
        final float right;

        Beast(Monster.Kind kind, float left, float right) {
            this.kind = kind;
            this.left = left;
            this.right = right;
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
        final boolean alternate;
        float time;

        Sparkle(float x, float y, float speed, float life, boolean alternate) {
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.life = life;
            this.alternate = alternate;
        }
    }

    // ---------------- toestand ----------------

    private final LevelData data;
    private final LevelTheme theme;
    private final int columns;
    private final float levelWidth;
    private final float gateX;
    // spelers: offline 2 op één toetsenbord, online 2 tot 4 (elk op een eigen computer)
    private Player[] players = new Player[0];
    private int[] slots = new int[0];             // spelernummer (1..4) van elke speler
    private float[] lastSafeX = new float[0];
    private int[] lastHealth = new int[0];
    private boolean[] down = new boolean[0];
    private final PauseMenu pauseMenu = new PauseMenu();

    // online (session == null: offline). De host (laagste spelernummer) rekent de wereld uit:
    // vijanden, waves, munten, kisten, arena en poort. De anderen tekenen wat de host stuurt.
    private OnlineSession session;
    private Player localPlayer;
    private final Map<Monster, Integer> monsterIds = new IdentityHashMap<>();
    private final Map<Integer, Monster> monstersById = new HashMap<>();
    private int nextMonsterId;
    private float playerSendTimer;
    private float worldSendTimer;
    private boolean wasHost;
    private int networkSpawned;                   // van de host: hoeveel vijanden de wave al stuurde
    private int networkRemaining = -1;            // van de host: hoeveel vijanden er nog over zijn
    private String networkMessage = "";
    private float networkMessageTime;

    private final int[] heights;        // grondhoogte per kolom (tegels)
    private final int[] ceiling;        // plafonddikte per kolom (tegels)
    private final Terrain terrain = this::groundHeight;
    private final Platform[] platforms;
    private final float[] platformX;
    private final float[] platformSurface;
    private final int[] platformTiles;
    private final List<Decor> decor;

    private final List<Monster> monsters = new ArrayList<>();
    private final List<Monster.Projectile> enemyArrows = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private final List<Sparkle> sparkles = new ArrayList<>();
    private Wave[] waves;
    private Wave activeWave;
    private int wavesCleared;

    private final Rewards rewards = new Rewards();
    private Player barrageOwner;
    private boolean barrageDealsDamage;   // false: pijlenregen van een andere computer (alleen tekenen)
    private static final float FIRE_DRAW_WIDTH = 84f;
    /** De arena van een bewaker is zo ver breder dan zijn eigen gebied (aan elke kant). */
    private static final float ARENA_MARGIN = 100f;
    private Monster arenaBoss;          // niet null: de arena is dicht
    private float arenaLeft;
    private float arenaRight;

    private float cameraX;
    private float levelTime;
    private float gateOpenTime;
    private float completeTime;
    private String bannerText = "";
    private String bannerSubText = "";
    private float bannerTime;

    // intro-dialoog aan het begin van elk level (archer links, knight rechts)
    private static final String[][] INTRO_DIALOGUE = {
            {},
            {"A|The Crystal Dungeon... the air hums with magic.", "K|Stay close. Skeletons will come from both sides.", "A|I'll cover you from range. Let's find the gate."},
            {"K|It's freezing in here. Keep moving.", "A|My bowstring is stiff with frost, but I can still shoot.", "K|Then let's not stand around. The gate is ahead."},
            {"A|These ruins are overgrown... something lives here.", "K|Watch for beasts hiding in the ruins.", "A|Together, then. Ready when you are."},
            {"K|The heat is unbearable. This is the last stretch.", "A|Fire pits everywhere. Watch your step!", "K|Beyond this lies the boss. Let's end this."},
    };
    private int dialogueLine;
    private boolean dialogueActive;
    private float dialogueTime;

    private float barrageTime = -1f;
    private float barrageX;
    private float barrageY;
    private boolean barrageHit;

    private final Color textColor = new Color();
    private final Color overlayColor = new Color(0f, 0f, 0f, 0f);
    private final Color sparkleColor = new Color();

    DungeonLevelScreen(LevelData data) {
        super(1280, 720);
        this.data = data;
        this.theme = data.theme;
        this.columns = data.columns;
        this.levelWidth = data.width();
        this.gateX = data.gateX();
        this.decor = data.decor;
        heights = new int[columns];
        ceiling = new int[columns];

        for (int[] segment : data.terrain) {
            for (int column = segment[0]; column < segment[1]; column++) {
                heights[column] = segment[2];
            }
        }
        for (int column = 0; column < columns; column++) {
            ceiling[column] = 1 + hash(column / 2, 31) % 2;   // 1 of 2 tegels dik, in blokjes van 2
        }

        float[][] layout = data.platforms;
        platforms = new Platform[layout.length];
        platformX = new float[layout.length];
        platformSurface = new float[layout.length];
        platformTiles = new int[layout.length];
        for (int i = 0; i < layout.length; i++) {
            float x = layout[i][0];
            int tiles = (int) layout[i][1];
            float surface = groundHeight(x, x + tiles * TILE) + layout[i][2];
            platformX[i] = x;
            platformTiles[i] = tiles;
            platformSurface[i] = surface;
            float[] bounds = theme.platformBounds(tiles);
            platforms[i] = new Platform(x + bounds[0], surface, bounds[1]);
        }

        // pilaren op vlakke grond zetten, niet achter een platform
        float half = theme.pillarHalfWidth();
        int count = 0;
        for (float wanted : data.pillars) {
            float x = pillarSpot(wanted, half);
            if (!Float.isNaN(x)) {
                data.pillars[count++] = x;
            }
        }
        data.pillars = java.util.Arrays.copyOf(data.pillars, count);
    }

    private float pillarSpot(float wanted, float half) {
        for (float distance = 0f; distance <= 288f; distance += 8f) {
            for (float x : new float[]{wanted + distance, wanted - distance}) {
                if (isFlat(x - half, x + half) && !underPlatform(x - half, x + half)) {
                    return x;
                }
            }
        }
        return Float.NaN;
    }

    private boolean underPlatform(float left, float right) {
        for (Platform platform : platforms) {
            if (right > platform.x - 16f && left < platform.x + platform.width + 16f) {
                return true;
            }
        }
        return false;
    }

    /** Zet decoratie precies op vlakke grond (kan pas als de plaatjes geladen zijn). */
    private void placeDecor() {
        for (Decor item : decor) {
            int[] bounds = theme.bounds(item.texture);
            float spot = flatSpot(item.x, bounds[0] * item.scale, bounds[1] * item.scale);
            item.hidden = Float.isNaN(spot);
            item.opened = false;
            if (!item.hidden) {
                item.drawX = spot;
                item.y = groundAt(spot + bounds[0] * item.scale) + item.stackOffset - bounds[2] * item.scale;
            }
        }
    }

    /**
     * Zoekt vlakbij x een plek waar het stuk van x+left tot x+right helemaal op even hoge grond staat
     * (niet half over een trede of kuil, en niet voor de poort).
     *
     * @return de gevonden x, of NaN als er in de buurt geen plek is
     */
    float flatSpot(float x, float left, float right) {
        for (float distance = 0f; distance <= 288f; distance += 8f) {
            for (float candidate : new float[]{x + distance, x - distance}) {
                if (isFlat(candidate + left, candidate + right)
                        && (candidate + right < gateX - 100f || candidate + left > gateX + 100f)) {
                    return candidate;
                }
            }
        }
        return Float.NaN;
    }

    private boolean isFlat(float left, float right) {
        if (left < 0f || right > levelWidth) {
            return false;
        }
        int first = (int) (left / TILE);
        int last = Math.min(columns - 1, (int) ((right - 0.5f) / TILE));
        for (int column = first; column <= last; column++) {
            if (heights[column] != heights[first] || heights[column] <= PIT_HEIGHT) {
                return false;
            }
        }
        return true;
    }

    // ---------------- terrein ----------------

    /** Hoogste grond tussen left en right. */
    private float groundHeight(float left, float right) {
        int first = MathUtils.clamp((int) Math.floor(left / TILE), 0, columns - 1);
        int last = MathUtils.clamp((int) Math.floor(right / TILE), 0, columns - 1);
        int highest = 0;
        for (int column = first; column <= last; column++) {
            highest = Math.max(highest, heights[column]);
        }
        return highest * TILE;
    }

    float groundAt(float x) {
        return groundHeight(x, x);
    }

    float ceilingBottom(float x) {
        int column = MathUtils.clamp((int) Math.floor(x / TILE), 0, columns - 1);
        return getWorldHeight() - ceiling[column] * TILE;
    }

    // ---------------- show / hide ----------------

    @Override
    public void show() {
        session = OnlineSession.current();
        buildPlayers();
        for (int i = 0; i < players.length; i++) {
            Player player = players[i];
            float spawnX = spawnX(i);
            player.reset(groundAt(spawnX));
            player.setDebugKeys(false);
            lastSafeX[i] = player.getX();
            lastHealth[i] = player.getHealth();
        }
        monsterIds.clear();
        monstersById.clear();
        nextMonsterId = 1;
        playerSendTimer = 0f;
        worldSendTimer = 0f;
        networkSpawned = 0;
        networkRemaining = -1;
        networkMessage = "";
        wasHost = simulatesWorld();

        monsters.clear();
        enemyArrows.clear();
        floatingTexts.clear();
        sparkles.clear();
        waves = data.waves.get();
        for (Wave wave : waves) {
            wave.groundY = groundAt(wave.centerX);
        }
        activeWave = null;
        wavesCleared = 0;
        for (Beast beast : simulatesWorld() ? data.beasts : List.<Beast>of()) {   // anders stuurt de host ze
            Monster boss = Monster.stationed(beast.kind, groundAt((beast.left + beast.right) / 2f),
                    beast.left, beast.right);
            boss.seal();
            monsters.add(boss);
        }

        if (data.number == 1) {
            Rewards.newRun();
        }
        rewards.reset();
        arenaBoss = null;

        levelTime = 0f;
        gateOpenTime = -1f;
        completeTime = -1f;
        barrageTime = -1f;
        showBanner("LEVEL " + data.number, "The " + data.name + " - reach the gate");
        dialogueLine = 0;
        dialogueTime = 0f;
        dialogueActive = session == null && introLines().length > 0;   // online loopt de wereld door: geen dialoog

        cameraX = getWorldWidth() / 2f;
        getWorldCamera().position.set(cameraX, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();
        pauseMenu.reset(getWorldHeight());

        PlayerAssets.load();
        Monster.loadAssets();
        theme.load();
        Rewards.loadAssets();
        GameApp.addSpriteSheet("firePillar", "sprites/fire/fire_pillar.png", 28, 68);
        GameApp.addSpriteSheet("fireWarning", "sprites/fire/fire_warning.png", 28, 16);
        GameApp.addSpriteSheet("fireEmbers", "sprites/fire/fire_embers.png", 28, 16);
        GameApp.addTexture("lvlBackground", data.background, Texture.TextureFilter.Linear);
        placeDecor();
        GameApp.addFont("lvlSmall", "fonts/basic.ttf", 18, true);
        GameApp.addFont("lvlMid", "fonts/basic.ttf", 30, true);
        GameApp.addFont("lvlBig", "fonts/basic.ttf", 64, true);
        GameApp.addFont("pauseMenuFont", "fonts/basic.ttf", 32, true);
        GameApp.addFont("pauseTitleFont", "fonts/basic.ttf", 64, true);
        GameApp.addTexture("portraitArcher", "sprites/portraits/archer-portrait-gritty.png");
        GameApp.addTexture("portraitKnight", "sprites/portraits/knight-portrait-gritty.png");
    }

    @Override
    public void hide() {
        PlayerAssets.dispose();
        Monster.disposeAssets();
        theme.dispose();
        Rewards.disposeAssets();
        GameApp.disposeSpritesheet("firePillar");
        GameApp.disposeSpritesheet("fireWarning");
        GameApp.disposeSpritesheet("fireEmbers");
        GameApp.disposeTexture("lvlBackground");
        GameApp.disposeFont("lvlSmall");
        GameApp.disposeFont("lvlMid");
        GameApp.disposeFont("lvlBig");
        GameApp.disposeFont("pauseMenuFont");
        GameApp.disposeFont("pauseTitleFont");
        GameApp.disposeTexture("portraitArcher");
        GameApp.disposeTexture("portraitKnight");
    }

    // ---------------- game loop ----------------

    @Override
    public void render(float delta) {
        super.render(delta);
        delta = Math.min(delta, 1f / 30f);

        // DEV: toets 9 springt naar het volgende level (alleen offline, anders raken de spelers elkaar kwijt)
        if (session == null && DevKeys.checkNextLevel(data.nextScreen)) {
            return;
        }

        if (session == null && data.skipKey && GameApp.isKeyJustPressed(Input.Keys.F)) {
            GameApp.switchScreen(data.nextScreen);
            return;
        }
        if (session != null && processNetwork()) {
            return;   // de host ging naar het volgende level
        }

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE) && completeTime < 0f && anyPlayerAlive()) {
            pauseMenu.toggle(getWorldHeight());
        }

        pauseMenu.update(delta);
        boolean menuOpen = pauseMenu.isPaused() || pauseMenu.getOverlayAlpha() > 0.01f;
        if (showingResults()) {
            completeTime += delta;
            if (completeTime > RESULTS_AFTER + 1.2f && GameApp.isKeyJustPressed(Input.Keys.ENTER)
                    && simulatesWorld()) {
                if (session != null) {
                    session.net.send("GO " + data.nextScreen);   // iedereen gaat mee
                }
                GameApp.switchScreen(data.nextScreen);
                return;
            }
        } else if (dialogueActive) {
            if (!menuOpen) {
                updateDialogue(delta);
            }
        } else if (session != null || !menuOpen) {
            // online loopt de wereld door; alleen je eigen speler staat stil zolang het menu open is
            if (updateGame(delta, menuOpen)) {
                return;
            }
        }
        if (session != null) {
            sendNetwork(delta);
        }

        drawWorld();
        drawEntities();
        drawForeground();
        drawHud();
        if (dialogueActive) {
            drawDialogue();
        }

        if (showingResults()) {
            rewards.drawResults(cameraX, getWorldWidth(), getWorldHeight(), "LEVEL " + data.number + " COMPLETE",
                    levelTime, completeTime - RESULTS_AFTER, slots, playerNames(), resultColors(),
                    simulatesWorld() ? "Press ENTER to continue" : "Waiting for P" + hostSlot() + " to continue...");
        }

        if (pauseMenu.getOverlayAlpha() > 0.01f) {
            PauseMenu.Action action = pauseMenu.render(delta, cameraX, getWorldHeight() / 2f,
                    getWorldWidth(), getWorldHeight(), getMouseX(), getMouseY());
            switch (action) {
                // online: terug naar het karakterscherm (nieuwe lobby)
                case RESTART -> GameApp.switchScreen(session != null ? "OnlineLobby" : data.screenName);
                case MAIN_MENU -> GameApp.switchScreen("MainMenuScreen");
                case EXIT -> Gdx.app.exit();
                default -> { }
            }
        }
    }

    /**
     * @param localFrozen het pauzemenu is open: je eigen speler doet niets (online loopt de rest door)
     * @return true als er naar een ander scherm is gewisseld
     */
    private boolean updateGame(float delta, boolean localFrozen) {
        boolean host = simulatesWorld();
        levelTime += delta;
        bannerTime = Math.max(0f, bannerTime - delta);
        networkMessageTime = Math.max(0f, networkMessageTime - delta);

        for (Player player : players) {
            if (localFrozen && !player.isRemote()) {
                continue;
            }
            player.update(delta, terrain, platforms, levelWidth);
            player.updateArrows(delta, levelWidth);
            // pijlen stoppen tegen rotswanden
            for (Player.Arrow arrow : new ArrayList<>(player.getArrows())) {
                if (arrow.getY() < groundAt(arrow.getX())) {
                    player.consumeArrow(arrow);
                }
            }
        }
        for (Player player : players) {
            if (!player.isRemote() && player.consumeHealRequest()) {
                // een potion geneest de dichtstbijzijnde andere speler die nog leeft
                Player target = nearestOtherLivingPlayer(player);
                if (target != null) {
                    target.receiveHeal(Player.HEAL_AMOUNT);
                }
            }
        }

        updateCamera(delta);
        float viewLeft = cameraX - getWorldWidth() / 2f;
        float viewRight = cameraX + getWorldWidth() / 2f;
        float maxPlayerX = isGateOpen() ? levelWidth : gateX - 90f;
        for (Player player : players) {
            if (player.getHealth() <= 0 || player.isRemote()) {
                continue;   // een dode speler blijft liggen; een andere computer houdt zijn eigen speler bij
            }
            player.clampX(viewLeft + VIEW_MARGIN, Math.min(viewRight - VIEW_MARGIN, maxPlayerX));
            if (arenaBoss != null) {
                player.clampX(arenaLeft + 30f, arenaRight - 30f);
            }
        }
        updateSpikes();

        if (host) {
            updateWaves(delta);
            updateMonsters(delta, viewLeft, viewRight);
            trackDamageTaken();
        } else {
            // de pijlen van de vijanden schuiven door tot de host de nieuwe plek stuurt
            for (Monster.Projectile arrow : enemyArrows) {
                arrow.update(delta, new Player[0], -1e6f, 1e6f);
            }
        }
        handlePlayerAttacks();
        for (Player player : players) {
            if (!player.isRemote() && player.consumeBarrageRequest()) {
                startBarrage(player);
            }
        }
        updateBarrage(delta);
        if (host) {
            updateEnrage();
            updateArena();
            for (Monster monster : monsters) {
                if (monster.consumeCrash()) {
                    addFloatingText("STUNNED!", "yellow-300", monster.getX(), monster.getTopY() + 20f);
                }
            }
            updateChests();
            for (Monster monster : monsters) {
                Player defender = monster.consumeDefender();
                if (defender != null) {
                    rewards.stats[slotOf(defender) - 1].perfects++;
                    Sfx.PERFECT.play();
                    addFloatingText(monster.wasDodged() ? "PERFECT DODGE!" : "PERFECT BLOCK!", "yellow-300",
                            defender.getX(), defender.getFeetY() + 100f);
                }
                int loot = monster.consumeLoot();
                if (loot > 0) {
                    rewards.burst(monster.getX(), monster.getBodyY() + 10f, loot);
                }
            }
            rewards.update(delta, players, slots, terrain);
        }
        updateFloatingTexts(delta);
        updateSparkles(delta, viewLeft);

        // de poort gaat pas open als alle waves en alle bewakers verslagen zijn
        if (host && gateOpenTime < 0f && wavesCleared == waves.length && !guardianAlive()) {
            gateOpenTime = 0f;
            Sfx.GATE.play();
        }
        if (gateOpenTime >= 0f) {
            gateOpenTime += delta;
        }
        if (host && completeTime < 0f && isGateOpen()) {
            for (Player player : players) {
                if (player.getHealth() > 0 && player.getX() >= gateX) {
                    completeTime = 0f;
                    showBanner("LEVEL COMPLETE", "You escaped the " + data.name);
                }
            }
        }
        if (completeTime >= 0f) {
            completeTime += delta;
            if (completeTime >= RESULTS_AFTER) {
                if (host) {
                    rewards.finish(players, slots);
                }
                bannerTime = 0f;
            }
        }

        if (allPlayersDown()) {
            Deathscreen.retryScreen = session != null ? "OnlineLobby" : data.screenName;
            GameApp.switchScreen("DeathScreen");
            return true;
        }
        return false;
    }

    private boolean anyPlayerAlive() {
        for (Player player : players) {
            if (player.getHealth() > 0) {
                return true;
            }
        }
        return false;
    }

    private boolean allPlayersDown() {
        for (Player player : players) {
            if (player.getHealth() > 0 || !player.isDeathAnimationFinished()) {
                return false;
            }
        }
        return players.length > 0;
    }

    private Player nearestOtherLivingPlayer(Player from) {
        Player nearest = null;
        for (Player other : players) {
            if (other != from && other.getHealth() > 0
                    && (nearest == null || Math.abs(other.getX() - from.getX()) < Math.abs(nearest.getX() - from.getX()))) {
                nearest = other;
            }
        }
        return nearest;
    }

    private boolean showingResults() {
        return completeTime >= RESULTS_AFTER;
    }

    /** Telt hoeveel leven elke speler sinds de vorige frame verloor (ook spelers op een andere computer). */
    private void trackDamageTaken() {
        for (int i = 0; i < players.length; i++) {
            Rewards.Stats stats = rewards.stats[slots[i] - 1];
            int health = players[i].getHealth();
            stats.damageTaken += Math.max(0, lastHealth[i] - health);
            lastHealth[i] = health;
            boolean isDown = health <= 0;
            if (isDown && !down[i]) {
                stats.downs++;
            }
            down[i] = isDown;
        }
    }

    /** Bewakers onder de helft worden woedend en roepen hulp. */
    private void updateEnrage() {
        for (Monster boss : new ArrayList<>(monsters)) {
            if (!boss.consumeEnrage()) {
                continue;
            }
            Monster.Kind[] help = switch (boss.getKind()) {
                case WEREWOLF -> new Monster.Kind[]{Monster.Kind.BAT, Monster.Kind.BAT};
                case WEREBEAR -> new Monster.Kind[]{Monster.Kind.SLIME, Monster.Kind.BAT};
                case ELITE_ORC -> new Monster.Kind[]{Monster.Kind.ARMORED_ORC, Monster.Kind.ORC};
                case DEMON -> new Monster.Kind[]{Monster.Kind.BLOOD_MONSTER, Monster.Kind.BLOOD_MONSTER};
                default -> new Monster.Kind[]{Monster.Kind.ORC, Monster.Kind.ORC};
            };
            for (int i = 0; i < help.length; i++) {
                float x = MathUtils.clamp(boss.getX() + (i == 0 ? -170f : 170f),
                        boss.getAreaLeft(), boss.getAreaRight());
                monsters.add(Monster.minion(help[i], x, boss.getGroundY(), boss.getAreaLeft(), boss.getAreaRight()));
            }
            showBanner(boss.getName().toUpperCase() + " IS ENRAGED", "It calls for help!");
        }
    }

    /** Schokgolven over de grond (binnen shape rendering). */
    private void drawGroundEffects() {
        for (Monster monster : monsters) {
            for (Monster.Shockwave wave : monster.getShockwaves()) {
                float y = monster.getGroundY();
                GameApp.drawRect(wave.getX() - 16f, y, 32f, 14f, "amber-400");
                GameApp.drawRect(wave.getX() - 9f, y + 14f, 18f, 14f, "amber-300");
                GameApp.drawRect(wave.getX() - 4f, y + 28f, 8f, 10f, "amber-200");
            }
        }
    }

    /**
     * Zodra een speler bij een bewaker binnenkomt gaat de arena dicht tot de bewaker dood is.
     * De andere speler komt mee naar binnen, zodat niemand van buitenaf kan schieten.
     */
    private void updateArena() {
        if (arenaBoss != null) {
            if (!arenaBoss.isAlive()) {
                arenaBoss = null;
                showBanner("GUARDIAN DEFEATED", "The way is open");
            }
            return;
        }
        for (Monster boss : monsters) {
            if (!boss.isBoss() || !boss.isAlive()) {
                continue;
            }
            float left = boss.getAreaLeft() - ARENA_MARGIN;
            float right = boss.getAreaRight() + ARENA_MARGIN;
            for (Player player : players) {
                if (player.getHealth() > 0 && player.getX() > left + 60f && player.getX() < right - 60f) {
                    lockArena(boss, player, left, right);
                    return;
                }
            }
        }
    }

    private void lockArena(Monster boss, Player first, float left, float right) {
        arenaBoss = boss;
        arenaLeft = left;
        arenaRight = right;
        boss.unseal();
        boss.roar();
        pullIntoArena(left, right, first.getX());
        if (session != null) {
            session.net.send("AR " + left + " " + right + " " + first.getX());   // de anderen komen ook binnen
        }
        showBanner(boss.getName().toUpperCase(), "The arena is sealed!");
    }

    /** Eigen spelers die buiten de arena staan komen bij de speler die hem dichtdeed. */
    private void pullIntoArena(float left, float right, float firstX) {
        Sfx.ARENA_SEAL.play();
        for (Player player : players) {
            if (!player.isRemote() && (player.getX() < left + 30f || player.getX() > right - 30f)) {
                float x = MathUtils.clamp(firstX, left + 60f, right - 60f);
                player.placeAt(x, groundAt(x));
            }
        }
    }

    /** Waarschuwing en vuurzuilen van de demon (binnen een sprite batch). */
    private void drawFlames() {
        for (Monster monster : monsters) {
            float ground = monster.getGroundY();
            for (Monster.Flame flame : monster.getFlames()) {
                float x = flame.getX() - FIRE_DRAW_WIDTH / 2f;
                float age = flame.getAge();
                if (age < Monster.Flame.EMBERS) {
                    int frame = Math.min(7, (int) (age / Monster.Flame.EMBERS * 8f));
                    GameApp.drawSpritesheetFrame("fireEmbers", 0, frame, x, ground, FIRE_DRAW_WIDTH, 48f);
                    continue;
                }
                if (age < Monster.Flame.WARNING) {
                    int frame = (int) (age / 0.11f) % 6;
                    GameApp.drawSpritesheetFrame("fireWarning", 0, frame, x, ground, FIRE_DRAW_WIDTH, 48f);
                    continue;
                }
                // 0-2 omhoog schieten, 3-8 branden, 9-11 doven
                float burning = age - Monster.Flame.WARNING;
                float left = Monster.Flame.BURNING - burning;
                int frame;
                if (burning < Monster.Flame.RISE) {
                    frame = Math.min(2, (int) (burning / Monster.Flame.RISE * 3f));
                } else if (left < 0.3f) {
                    frame = 9 + Math.min(2, (int) ((0.3f - Math.max(0f, left)) / 0.1f));
                } else {
                    frame = 3 + (int) (burning / 0.09f) % 6;
                }
                GameApp.drawSpritesheetFrame("fireWarning", 0, (int) (burning / 0.11f) % 6,
                        x - 12f, ground, FIRE_DRAW_WIDTH + 24f, 40f);   // vuur dat over de grond spat
                GameApp.drawSpritesheetFrame("firePillar", 0, frame, x, ground,
                        FIRE_DRAW_WIDTH, Monster.Flame.HEIGHT + 4f);
            }
        }
    }

    /** Tralies aan beide kanten van een dichte arena (binnen shape rendering). */
    private void drawArenaWalls() {
        if (arenaBoss == null) {
            return;
        }
        float bottom = arenaBoss.getGroundY();
        for (float wall : new float[]{arenaLeft, arenaRight}) {
            for (int bar = -1; bar <= 1; bar++) {
                GameApp.drawRect(wall + bar * 14f - 3f, bottom, 6f, getWorldHeight() - bottom, "slate-800");
                GameApp.drawRect(wall + bar * 14f - 1f, bottom, 2f, getWorldHeight() - bottom, "slate-500");
            }
            for (float y = bottom + 40f; y < getWorldHeight(); y += 110f) {
                GameApp.drawRect(wall - 20f, y, 40f, 8f, "slate-700");
            }
        }
    }

    /** Loop tegen een kist aan om hem te openen. */
    private void updateChests() {
        for (Decor item : decor) {
            if (item.hidden || item.opened || !item.texture.contains("chest")) {
                continue;
            }
            float center = item.drawX + GameApp.getTextureWidth(item.texture) * item.scale / 2f;
            for (Player player : players) {
                if (player.getHealth() > 0 && Math.abs(player.getX() - center) < 45f
                        && Math.abs(player.getFeetY() - groundAt(center)) < 20f) {
                    item.opened = true;
                    rewards.burst(center, groundAt(center) + 40f, CHEST_COINS);
                    break;
                }
            }
        }
    }

    /** In een kuil gevallen: au, en terug naar de laatste veilige plek. */
    private void updateSpikes() {
        for (int i = 0; i < players.length; i++) {
            Player player = players[i];
            if (player.isRemote()) {
                continue;   // die computer let zelf op kuilen
            }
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

    private boolean guardianAlive() {
        for (Monster monster : monsters) {
            if (monster.isBoss() && monster.isAlive()) {
                return true;
            }
        }
        return false;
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

        if (simulatesWorld() && activeWave == null && wavesCleared < waves.length && count > 0
                && followX >= waves[wavesCleared].triggerX - 40f) {
            startWave(waves[wavesCleared]);
        }

        float targetX = activeWave != null ? activeWave.centerX : followX;
        if (arenaBoss != null) {
            targetX = (arenaLeft + arenaRight) / 2f;
        }
        targetX = MathUtils.clamp(targetX, half, levelWidth - half);
        float speed = activeWave != null || arenaBoss != null ? 5f : 9f;
        cameraX += (targetX - cameraX) * Math.min(1f, delta * speed);
        getWorldCamera().position.set(cameraX, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();
    }

    // ---------------- waves ----------------

    private void startWave(Wave wave) {
        activeWave = wave;
        wave.spawnTimer = FIRST_SPAWN_DELAY;
        showBanner("WAVE " + (wavesCleared + 1) + " / " + waves.length,
                wave.rightSpawnX > 0f ? "Defeat the gate guards!" : "Defeat all enemies");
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
        x = MathUtils.clamp(x, 30f, levelWidth - 30f);
        Monster monster = new Monster(spawn.kind, x, wave.groundY);
        wave.members.add(monster);
        monsters.add(monster);
    }

    /** Wave gehaald: de host zegt het tegen iedereen, elke computer beloont zijn eigen speler(s). */
    private void rewardWaveClear() {
        if (session != null) {
            session.net.send("WC");
        }
        rewardOwnPlayers();
    }

    /** Wie dood is komt terug bij een speler die nog leeft; wie leeft krijgt wat leven terug. */
    private void rewardOwnPlayers() {
        for (int i = 0; i < players.length; i++) {
            Player player = players[i];
            if (player.isRemote()) {
                continue;
            }
            Player partner = nearestOtherLivingPlayer(player);
            if (player.getHealth() <= 0 && partner != null) {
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
            monster.clampX(30f, levelWidth - 30f);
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
            if (player.isRemote()) {
                continue;   // die computer controleert zijn eigen treffers en stuurt ze naar de host
            }
            for (Monster monster : monsters) {
                if (!monster.isAlive()) {
                    continue;
                }
                if (player.getHealth() > 0
                        && Math.abs(monster.getBodyY() - (player.getFeetY() + 16f)) <= 75f) {
                    float toPlayer = Math.signum(player.getX() - monster.getX());
                    int damage = player.tryMeleeHit(monster, monster.getX() + toPlayer * Math.min(monster.getExtraWidth(),
                            Math.abs(player.getX() - monster.getX())));
                    if (damage > 0) {
                        boolean bash = player.isShieldBashing();
                        hitMonster(player, monster, damage, monster.getX() < player.getX() ? -1f : 1f,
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
                            && Math.abs(arrow.getY() - monster.getBodyY()) <= (monster.isFlying() ? 62f : (monster.isBoss() ? 80f : 40f))) {
                        hitMonster(player, monster, arrow.isPiercing() ? 25 : 15,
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

    private void hitMonster(Player attacker, Monster monster, int damage, float direction, boolean guardBreak,
                            float stunTime) {
        if (!simulatesWorld()) {
            // niet de host: de host past de schade toe (en laat de cijfers aan iedereen zien)
            Integer id = monsterIds.get(monster);
            if (id != null) {
                session.net.send("MH " + id + " " + damage + " " + direction + " " + (guardBreak ? 1 : 0)
                        + " " + stunTime);
            }
            return;
        }
        int health = monster.getHealth();
        int dealt = monster.takeDamage(damage, direction, guardBreak);
        if (dealt > 0) {
            if (attacker != null) {
                Rewards.Stats stats = rewards.stats[slotOf(attacker) - 1];
                stats.damageDealt += Math.min(dealt, health);
                if (!monster.isAlive()) {
                    stats.kills++;
                }
            }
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
        barrageOwner = caster;
        barrageDealsDamage = true;
        barrageX = target.getX();
        barrageY = target.isFlying() ? target.getSpriteY() : target.getSpriteY() + 10f;
        barrageTime = 0f;
        barrageHit = false;
        if (session != null) {
            session.net.send("B " + barrageX + " " + barrageY);   // de anderen zien hem ook
        }
    }

    private void updateBarrage(float delta) {
        if (barrageTime < 0f) {
            return;
        }
        barrageTime += delta;
        if (!barrageHit && barrageTime >= 4 * BARRAGE_FRAME_TIME) {
            barrageHit = true;
            for (Monster monster : new ArrayList<>(monsters)) {
                if (barrageDealsDamage && monster.isAlive() && Math.abs(monster.getX() - barrageX) <= BARRAGE_RADIUS
                        && Math.abs(monster.getBodyY() - barrageY) <= 120f) {
                    hitMonster(barrageOwner, monster, BARRAGE_DAMAGE, 0f, false, 0f);
                }
            }
        }
        if (barrageTime >= 14 * BARRAGE_FRAME_TIME) {
            barrageTime = -1f;
        }
    }

    // ---------------- intro-dialoog ----------------

    private String[] introLines() {
        return INTRO_DIALOGUE[MathUtils.clamp(data.number, 0, INTRO_DIALOGUE.length - 1)];
    }

    private void updateDialogue(float delta) {
        dialogueTime += delta;
        bannerTime = 0f;
        if (dialogueTime > 0.2f && (GameApp.isKeyJustPressed(Input.Keys.ENTER)
                || GameApp.isKeyJustPressed(Input.Keys.SPACE)
                || GameApp.isButtonJustPressed(Input.Buttons.LEFT))) {
            dialogueLine++;
            dialogueTime = 0f;
            if (dialogueLine >= introLines().length) {
                dialogueActive = false;
            }
        }
    }

    private void drawDialogue() {
        String[] lines = introLines();
        if (dialogueLine >= lines.length) {
            return;
        }
        boolean archer = lines[dialogueLine].startsWith("A|");
        String text = lines[dialogueLine].substring(2);
        float left = cameraX - getWorldWidth() / 2f;
        float boxW = getWorldWidth() - 160f;
        float boxH = 150f;
        float boxX = left + 80f;
        float boxY = 24f;
        float portrait = 110f;
        float portraitY = boxY + (boxH - portrait) / 2f;
        float archerX = boxX + 24f;
        float knightX = boxX + boxW - 24f - portrait;
        float textX = archerX + portrait + 36f;
        float t = 12f;                                    // dikte van de stenen rand

        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();

        // stenen rand van bakstenen, het paneel erbinnen is half doorzichtig zodat je het spel blijft zien
        GameApp.drawRect(boxX - 4f, boxY - 4f, boxW + 8f, boxH + 8f, OUTLINE);
        for (float bx = boxX, i = 0; bx < boxX + boxW; bx += 36f, i++) {
            float w = Math.min(36f, boxX + boxW - bx);
            for (int row = 0; row < 2; row++) {
                float by = row == 0 ? boxY : boxY + boxH - t;
                brickColor.set((int) i % 3 == 0 ? STONE_DARK : STONE);
                shade(brickColor, (int) i * 31 + row * 7);
                GameApp.drawRect(bx + 1f, by + 1f, w - 2f, t - 2f, brickColor);
                GameApp.drawRect(bx + 1f, by + t - 4f, w - 2f, 2f, row == 0 ? STONE_LIGHT : STONE_DARK);
            }
        }
        for (float by = boxY + t, i = 0; by < boxY + boxH - t; by += 30f, i++) {
            float h = Math.min(30f, boxY + boxH - t - by);
            for (int side = 0; side < 2; side++) {
                float bx = side == 0 ? boxX : boxX + boxW - t;
                brickColor.set(((int) i + side) % 2 == 0 ? STONE : STONE_DARK);
                shade(brickColor, (int) i * 17 + side * 5);
                GameApp.drawRect(bx + 1f, by + 1f, t - 2f, h - 2f, brickColor);
            }
        }

        // paneel
        panelColor.set(RECESS.r, RECESS.g, RECESS.b, 0.80f);
        GameApp.drawRect(boxX + t, boxY + t, boxW - 2 * t, boxH - 2 * t, panelColor);
        // vuil, vlekken en schimmel op het paneel
        for (int n = 0; n < 90; n++) {
            float gx = boxX + t + noise(n, 1) * (boxW - 2 * t - 6f);
            float gy = boxY + t + noise(n, 2) * (boxH - 2 * t - 6f);
            float gs = 2f + noise(n, 3) * 6f;
            grimeColor.set(n % 5 == 0 ? 0.22f : 0f, n % 5 == 0 ? 0.04f : 0f, 0f, 0.10f + noise(n, 4) * 0.18f);
            GameApp.drawRect(gx, gy, gs * 2f, gs, grimeColor);
        }
        // donkere rand binnenin (vignet) en een bloedvlek
        grimeColor.set(0f, 0f, 0f, 0.35f);
        GameApp.drawRect(boxX + t, boxY + t, boxW - 2 * t, 6f, grimeColor);
        GameApp.drawRect(boxX + t, boxY + boxH - t - 6f, boxW - 2 * t, 6f, grimeColor);
        grimeColor.set(0.36f, 0.05f, 0.06f, 0.35f);
        GameApp.drawRect(boxX + boxW * 0.55f, boxY + t, 26f, 7f, grimeColor);
        GameApp.drawRect(boxX + boxW * 0.55f + 6f, boxY + t - 0f, 5f, 3f, grimeColor);
        // barsten in de steen
        GameApp.drawRect(boxX + boxW * 0.32f, boxY + boxH - t - 22f, 3f, 22f, OUTLINE);
        GameApp.drawRect(boxX + boxW * 0.32f - 8f, boxY + boxH - t - 22f, 8f, 3f, OUTLINE);
        GameApp.drawRect(boxX + boxW * 0.71f, boxY + t, 3f, 18f, OUTLINE);
        GameApp.drawRect(boxX + boxW * 0.71f + 3f, boxY + t + 15f, 9f, 3f, OUTLINE);

        // ijzeren portretframes: de spreker heeft een bronzen gloed
        drawIronFrame(archerX, portraitY, portrait, archer);
        drawIronFrame(knightX, portraitY, portrait, !archer);
        // ijzeren hoekplaten met klinknagels
        float[] cx = {boxX - 2f, boxX + boxW - 22f};
        float[] cy = {boxY - 2f, boxY + boxH - 22f};
        for (float px : cx) {
            for (float py : cy) {
                GameApp.drawRect(px, py, 24f, 24f, OUTLINE);
                GameApp.drawRect(px + 2f, py + 2f, 20f, 20f, IRON);
                GameApp.drawRect(px + 2f, py + 14f, 20f, 8f, STONE_LIGHT);
                GameApp.drawRect(px + 8f, py + 8f, 8f, 8f, BRONZE);
                GameApp.drawRect(px + 10f, py + 10f, 3f, 3f, STONE_LIGHT);
            }
        }
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        GameApp.drawTexture("portraitArcher", archerX, portraitY, portrait, portrait);
        GameApp.drawTexture("portraitKnight", knightX, portraitY, portrait, portrait);
        textColor.set(0f, 0f, 0f, 0.8f);
        GameApp.drawText("lvlMid", archer ? "ARCHER" : "KNIGHT", textX + 2f, boxY + boxH - t - 14f, textColor);
        GameApp.drawText("lvlMid", archer ? "ARCHER" : "KNIGHT", textX, boxY + boxH - t - 12f, BRONZE);
        GameApp.drawText("lvlSmall", text, textX + 1f, boxY + boxH - t - 55f, textColor);
        GameApp.drawText("lvlSmall", text, textX, boxY + boxH - t - 53f, "slate-200");
        GameApp.drawText("lvlSmall", "ENTER / click  " + (dialogueLine + 1) + "/" + lines.length,
                textX, boxY + t + 14f, "slate-500");
        GameApp.endSpriteRendering();

        // de luisteraar wordt gedimd
        GameApp.startShapeRenderingFilled();
        grimeColor.set(0f, 0f, 0f, 0.55f);
        GameApp.drawRect(archer ? knightX : archerX, portraitY, portrait, portrait, grimeColor);
        GameApp.endShapeRendering();
        GameApp.disableTransparency();
    }

    private void drawIronFrame(float x, float y, float size, boolean active) {
        GameApp.drawRect(x - 8f, y - 8f, size + 16f, size + 16f, OUTLINE);
        GameApp.drawRect(x - 6f, y - 6f, size + 12f, size + 12f, active ? BRONZE : IRON);
        GameApp.drawRect(x - 6f, y + size + 2f, size + 12f, 4f, active ? STONE_LIGHT : STONE);
        GameApp.drawRect(x - 2f, y - 2f, size + 4f, size + 4f, OUTLINE);
        GameApp.drawRect(x - 7f, y - 7f, 5f, 5f, STONE_LIGHT);
        GameApp.drawRect(x + size + 2f, y - 7f, 5f, 5f, STONE_LIGHT);
        GameApp.drawRect(x - 7f, y + size + 2f, 5f, 5f, STONE_LIGHT);
        GameApp.drawRect(x + size + 2f, y + size + 2f, 5f, 5f, STONE_LIGHT);
    }

    /** Vaste pseudo-willekeur 0..1, zodat de vlekken niet flikkeren. */
    private static float noise(int n, int salt) {
        int h = n * 73856093 ^ salt * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xffff) / 65535f;
    }

    private static void shade(Color color, int seed) {
        float k = 0.85f + noise(seed, 9) * 0.3f;
        color.set(Math.min(1f, color.r * k), Math.min(1f, color.g * k), Math.min(1f, color.b * k), 1f);
    }

    // ---------------- teksten en effecten ----------------

    private void showBanner(String text, String subText) {
        bannerText = text;
        bannerSubText = subText;
        bannerTime = 2.8f;
        if (session != null && simulatesWorld() && levelTime > 0f) {
            session.net.send("BN " + text + "\t" + subText);   // de host vertelt het aan iedereen
        }
    }

    private void addFloatingText(String text, String color, float x, float y) {
        floatingTexts.add(new FloatingText(text, color, x + MathUtils.random(-12f, 12f), y));
        if (session != null && simulatesWorld()) {
            session.net.send("FT " + color + " " + x + " " + y + " " + text);
        }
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
            float height = theme.particlesFall ? MathUtils.random(150f, 480f) : MathUtils.random(10f, 260f);
            float speed = MathUtils.random(12f, 30f) * (theme.particlesFall ? -1.6f : 1f);
            sparkles.add(new Sparkle(x, groundAt(x) + height,
                    speed, MathUtils.random(2.5f, 5f), MathUtils.randomBoolean(0.35f)));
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

    static int hash(int x, int y) {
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
        int lastColumn = Math.min(columns - 1, (int) Math.ceil(viewRight / TILE) + 1);

        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();

        // 1. één doorlopend achtergrondplaatje
        GameApp.getSpriteBatch().setColor(theme.backgroundTint);
        LevelBackground.draw("lvlBackground", viewLeft, levelWidth, BACKGROUND_BOTTOM,
                getWorldWidth(), getWorldHeight());

        // 2. pilaren, watervallen en andere dingen achter het level
        theme.drawBackdrop(this, data.pillars, viewLeft, viewRight, levelTime);
        GameApp.getSpriteBatch().setColor(theme.backdropTint);
        for (Decor item : decor) {
            if (item.background) {
                drawDecor(item, viewLeft, viewRight);
            }
        }
        theme.drawPillarLights(this, data.pillars, viewLeft, viewRight, levelTime);
        GameApp.endSpriteRendering();

        // 3. de donkere gang achter de poort
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        float gateGround = groundAt(gateX);
        GameApp.drawRect(gateX - 8 * GATE_SCALE, gateGround, 16 * GATE_SCALE, 22 * GATE_SCALE, "black");
        GameApp.endShapeRendering();
        GameApp.disableTransparency();

        // 4. poort, grond, platforms en decoratie op de grond
        GameApp.startSpriteRendering();
        drawGate(gateGround);
        for (int column = firstColumn; column <= lastColumn; column++) {
            theme.drawGroundColumn(heights, column, levelTime);
        }
        for (int i = 0; i < platforms.length; i++) {
            if (platformX[i] <= viewRight && platformX[i] + platformTiles[i] * TILE >= viewLeft) {
                theme.drawPlatform(platformX[i], platformTiles[i], platformSurface[i]);
            }
        }
        for (Decor item : decor) {
            if (!item.background) {
                if (item.opened) {
                    GameApp.getSpriteBatch().setColor(0.45f, 0.45f, 0.45f, 1f);
                }
                drawDecor(item, viewLeft, viewRight);
                GameApp.getSpriteBatch().setColor(Color.WHITE);
            }
        }
        GameApp.endSpriteRendering();
    }

    private void drawDecor(Decor item, float viewLeft, float viewRight) {
        float width = GameApp.getTextureWidth(item.texture) * item.scale;
        float height = GameApp.getTextureHeight(item.texture) * item.scale;
        if (item.hidden || item.drawX + width < viewLeft || item.drawX > viewRight) {
            return;
        }
        GameApp.drawTexture(item.texture, item.drawX, item.y, width, height);
    }

    private void drawGate(float gateGround) {
        float width = theme.gateWidth * GATE_SCALE;
        float height = theme.gateHeight * GATE_SCALE;
        float x = gateX - width / 2f;
        float y = gateGround - theme.gateBottomEmpty * GATE_SCALE;
        if (gateOpenTime < 0f) {
            GameApp.drawTexture(theme.gateClosed, x, y, width, height);
            return;
        }
        float t = Math.min(1f, gateOpenTime / GATE_OPEN_DURATION);
        float shake = t < 1f ? MathUtils.random(-2f, 2f) : 0f;
        GameApp.drawTexture(theme.gateOpen, x, y, width, height);
        if (t < 1f) {
            GameApp.getSpriteBatch().setColor(1f, 1f, 1f, 1f - t);
            GameApp.drawTexture(theme.gateClosed, x + shake, y + t * 40f, width, height);
            GameApp.getSpriteBatch().setColor(Color.WHITE);
        }
    }

    /** Plafond en wat eraan hangt, voor alles langs; plus zwevende deeltjes. */
    private void drawForeground() {
        float viewLeft = cameraX - getWorldWidth() / 2f;
        float viewRight = viewLeft + getWorldWidth();
        int firstColumn = Math.max(0, (int) Math.floor(viewLeft / TILE) - 2);
        int lastColumn = Math.min(columns - 1, (int) Math.ceil(viewRight / TILE) + 1);

        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        drawArenaWalls();
        drawGroundEffects();
        for (Sparkle sparkle : sparkles) {
            float fade = Math.min(1f, Math.min(sparkle.time / 0.5f, (sparkle.life - sparkle.time) / 0.8f));
            float twinkle = 0.6f + 0.4f * MathUtils.sin(sparkle.time * 8f + sparkle.x);
            sparkleColor.set(sparkle.alternate ? theme.particleAlternate : theme.particle);
            sparkleColor.a = fade * twinkle * 0.8f;
            GameApp.drawRect(sparkle.x, sparkle.y, 3f, 3f, sparkleColor);
        }
        GameApp.endShapeRendering();
        GameApp.disableTransparency();

        GameApp.startSpriteRendering();
        for (int column = firstColumn; column <= lastColumn; column++) {
            theme.drawCeilingColumn(column, ceiling[column], getWorldHeight() - ceiling[column] * TILE);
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
        for (Monster monster : monsters) {
            String warning = monster.getSpecialWarning();
            if (warning != null) {
                GameApp.drawTextCentered("lvlMid", warning, monster.getX(), monster.getTopY() + 40f, "yellow-300");
            }
            if (monster.isAboutToStrike()) {
                GameApp.drawTextCentered("lvlMid", "!", monster.getX(), monster.getTopY() + 30f, "yellow-300");
            }
        }
        drawFlames();
        rewards.drawCoins(levelTime);
        for (Player player : players) {
            drawPlayer(player);
        }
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
        float top = getWorldHeight();
        float barY = top - HEALTH_BAR_MARGIN - HEALTH_BAR_HEIGHT;
        int count = players.length;
        float barWidth = count <= 2 ? HEALTH_BAR_WIDTH : 250f;
        float progressX = cameraX - 200f;
        float progressY = top - 88f;
        String[] names = playerNames();

        Monster boss = findEngagedBeast(left, left + getWorldWidth());

        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        for (int i = 0; i < count; i++) {
            Player player = players[i];
            float barX = healthBarX(i, left, barWidth);
            drawDungeonBar(barX, barY, barWidth, HEALTH_BAR_HEIGHT,
                    (float) player.getHealth() / player.getMaxHealth(), SLOT_HEALTH[slots[i] - 1]);
            if (hasBlock(player)) {
                // block: geel = klaar of bezig, grijs = aan het opladen
                drawBar(barX, barY - 40f, 150f, 8f, player.getBlockMeter(),
                        player.isBlockReady() ? "amber-400" : "slate-400");
            }
        }
        for (Monster monster : monsters) {
            if (monster.isAlive() && monster.isEngaged() && !monster.isBoss()) {
                drawBar(monster.getX() - 35f, monster.getTopY(), 70f, 8f,
                        (float) monster.getHealth() / monster.getMaxHealth(), "red-500");
            }
        }
        if (boss != null) {
            drawDungeonBar(cameraX - 250f, top - 150f, 500f, 18f,
                    (float) boss.getHealth() / boss.getMaxHealth(), BOSS_HEALTH);
        }
        for (Player player : players) {
            drawHealHoldBar(player);
        }
        GameApp.drawRect(progressX, progressY, 400f, 4f, "slate-600");
        float gateMarker = progressX + 400f * gateX / levelWidth;
        GameApp.drawRect(gateMarker - 4f, progressY - 6f, 8f, 16f, isGateOpen() ? "green-400" : "amber-400");
        for (Wave wave : waves) {
            float waveMarker = progressX + 400f * wave.centerX / levelWidth;
            GameApp.drawRect(waveMarker - 2f, progressY - 3f, 4f, 10f, "red-400");
        }
        for (int i = 0; i < count; i++) {
            GameApp.drawCircle(progressX + 400f * players[i].getX() / levelWidth, progressY + 2f, 6f,
                    SLOT_COLOR[slots[i] - 1]);
        }
        float fade = Math.max(0f, 1f - levelTime / 0.8f);
        if (completeTime >= 0f || dialogueActive) {      // tijdens de dialoog blijft het spel zichtbaar
            fade = 0f;
        }
        if (fade > 0f) {
            overlayColor.set(0f, 0f, 0f, fade);
            GameApp.drawRect(left, 0f, getWorldWidth(), getWorldHeight(), overlayColor);
        }
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        for (int i = 0; i < count; i++) {
            Player player = players[i];
            float barX = healthBarX(i, left, barWidth);
            // zonder block-balk schuiven munten en potions wat omhoog
            float infoY = hasBlock(player) ? barY - 72f : barY - 58f;
            GameApp.drawText("lvlSmall", names[i] + "  " + player.getHealth() + " / " + player.getMaxHealth()
                    + (player.getHealth() <= 0 ? "   (revives after the wave)" : ""), barX, barY - 14f, "white");
            if (hasBlock(player)) {
                GameApp.drawText("lvlSmall", "BLOCK", barX + 160f, barY - 41f, "slate-300");
            }
            GameApp.drawSpritesheetFrame("coin", 0, 0, barX, infoY, 24f, 24f);
            GameApp.drawText("lvlSmall", "x " + rewards.stats[slots[i] - 1].coins, barX + 32f, infoY + 4f, "amber-200");
            // potion-logo met het aantal potions, onder de coins
            Player.drawPotionIcon(barX + 12f, infoY - 18f, 26f);
            GameApp.drawText("lvlSmall", "x " + player.getPotions(), barX + 32f, infoY - 26f, "white");
        }
        GameApp.drawTextCentered("lvlSmall", objectiveText(), cameraX, top - 40f, "amber-200");
        GameApp.drawTextCentered("lvlSmall", "GATE", gateMarker, progressY + 22f, "white");
        if (boss != null) {
            GameApp.drawTextCentered("lvlSmall", boss.getName().toUpperCase(), cameraX, top - 118f, "purple-200");
        }
        if (networkMessageTime > 0f) {
            GameApp.drawTextCentered("lvlSmall", networkMessage, cameraX, top - 178f, "red-300");
        }
        if (levelTime < 12f) {
            textColor.set(Color.WHITE);
            textColor.a = Math.min(1f, (12f - levelTime) / 2f);
            if (session != null) {
                GameApp.drawText("lvlSmall", "ONLINE - you are " + names[indexOf(localPlayer)]
                                + ":  A/D move  W jump  SPACE/mouse attack  B heavy  C/V abilities  S block  L-SHIFT dash  Q heal",
                        left + 20f, 26f, textColor);
            } else {
                GameApp.drawText("lvlSmall", "P1 " + names[0]
                                + ": A/D move  W jump  SPACE attack  B heavy  C/V abilities  S block  L-SHIFT dash  Q heal",
                        left + 20f, 52f, textColor);
                GameApp.drawText("lvlSmall", "P2 " + names[1]
                                + ": ARROWS move/jump  NUM1 attack  NUM2 heavy  NUM3/NUM6 abilities  DOWN block  NUM-ENTER dash  NUM-. heal",
                        left + 20f, 26f, textColor);
            }
            GameApp.drawText("lvlSmall", "Block or dash right when an enemy shows ! - it gets stunned and takes double damage.",
                    left + 20f, 78f, textColor);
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

    /** Levensbalken over de bovenkant verdeeld: de eerste links, de laatste rechts. */
    private float healthBarX(int index, float viewLeft, float barWidth) {
        if (players.length <= 1) {
            return viewLeft + HEALTH_BAR_MARGIN;
        }
        float room = getWorldWidth() - 2f * HEALTH_BAR_MARGIN - barWidth;
        return viewLeft + HEALTH_BAR_MARGIN + room * index / (players.length - 1);
    }

    private static boolean hasBlock(Player player) {
        return "knight".equals(player.getCharacterType());
    }

    /** Groene balk boven de speler die volloopt zolang je de heal-toets ingedrukt houdt. */
    private void drawHealHoldBar(Player player) {
        float progress = player.getHealHoldProgress();
        if (progress <= 0f) {
            return;
        }
        drawBar(player.getX() - 40f, player.getSpriteY() + 110f, 80f, 10f, progress, "green-400");
    }

    private void drawBar(float x, float y, float width, float height, float fraction, String color) {
        GameApp.drawRect(x, y, width, height, "slate-950");
        GameApp.drawRect(x + 2f, y + 2f, Math.max(0f, (width - 4f) * fraction), height - 4f, color);
    }

    /** Levensbalk in kerkerstijl: stenen rand, ijzeren eindstukken met klinknagels, streepjes per 10%. */
    private void drawDungeonBar(float x, float y, float width, float height, float fraction, Color fill) {
        // stenen rand
        GameApp.drawRect(x - 6f, y - 6f, width + 12f, height + 12f, OUTLINE);
        GameApp.drawRect(x - 4f, y - 4f, width + 8f, height + 8f, STONE);
        GameApp.drawRect(x - 4f, y + height + 2f, width + 8f, 2f, STONE_LIGHT);
        GameApp.drawRect(x - 4f, y - 4f, width + 8f, 2f, STONE_DARK);
        GameApp.drawRect(x, y, width, height, RECESS);

        // vulling met een lichte bovenkant en een schaduw onderin
        float filled = width * MathUtils.clamp(fraction, 0f, 1f);
        float edge = Math.round(height / 5f);
        GameApp.drawRect(x, y, filled, height, fill);
        GameApp.drawRect(x, y + height - edge * 2f, filled, edge, barShade.set(fill).lerp(Color.WHITE, 0.35f));
        GameApp.drawRect(x, y, filled, edge, barShade.set(fill).lerp(Color.BLACK, 0.4f));
        for (int i = 1; i < 10; i++) {
            GameApp.drawRect(x + width * i / 10f - 1f, y, 2f, height, OUTLINE);
        }

        // ijzeren eindstukken
        for (float capX : new float[]{x - 14f, x + width + 2f}) {
            GameApp.drawRect(capX - 2f, y - 11f, 16f, height + 22f, OUTLINE);
            GameApp.drawRect(capX, y - 9f, 12f, height + 18f, IRON);
            GameApp.drawRect(capX, y - 9f, 3f, height + 18f, STONE_LIGHT);
            GameApp.drawRect(capX + 4f, y + height + 1f, 4f, 4f, BRONZE);
            GameApp.drawRect(capX + 4f, y - 5f, 4f, 4f, BRONZE);
            GameApp.drawRect(capX + 3f, y + height / 2f - 3f, 6f, 6f, fill);      // edelsteen
        }
    }

    private Monster findEngagedBeast(float viewLeft, float viewRight) {
        for (Monster monster : monsters) {
            if (monster.isBoss() && monster.isAlive() && monster.isEngaged()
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
                    + "   -   enemies left: "
                    + (networkRemaining >= 0 && !simulatesWorld() ? networkRemaining : activeWave.remaining());
        }
        if (isGateOpen()) {
            return "The gate is open - walk through it!";
        }
        if (gateOpenTime >= 0f) {
            return "The gate is opening...";
        }
        if (wavesCleared == waves.length) {
            return "Defeat the guardian to open the gate";
        }
        return "Fight your way to the gate   (waves cleared: " + wavesCleared + " / " + waves.length + ")";
    }

    // ---------------- spelers ----------------

    /** Offline: twee spelers op één toetsenbord. Online: één speler per spelernummer uit de lobby. */
    private void buildPlayers() {
        localPlayer = null;
        if (session == null) {
            players = new Player[]{
                    YourGameScreen.createPlayer(localCharacters[0], 200f, true),
                    YourGameScreen.createPlayer(localCharacters[1], 330f, false)};
            slots = new int[]{1, 2};
        } else {
            List<Player> list = new ArrayList<>();
            List<Integer> numbers = new ArrayList<>();
            for (int slot = 1; slot <= OnlineSession.MAX_PLAYERS; slot++) {
                CharacterCatalog.Entry entry = CharacterCatalog.get(session.roster[slot - 1]);
                if (!entry.isAvailable()) {
                    continue;   // dit spelernummer doet niet mee
                }
                // online speelt iedereen met de toetsen van speler 1 (WASD...)
                Player player = YourGameScreen.createPlayer(entry.type(), spawnXForSlot(slot), true);
                if (slot == session.mySlot) {
                    localPlayer = player;
                } else {
                    player.setRemoteControl(remoteControlFor(slot));
                }
                list.add(player);
                numbers.add(slot);
            }
            players = list.toArray(new Player[0]);
            slots = numbers.stream().mapToInt(Integer::intValue).toArray();
        }
        lastSafeX = new float[players.length];
        lastHealth = new int[players.length];
        down = new boolean[players.length];
    }

    private float spawnX(int index) {
        return session == null ? (index == 0 ? 200f : 330f) : spawnXForSlot(slots[index]);
    }

    private static float spawnXForSlot(int slot) {
        return 200f + (slot - 1) * 110f;
    }

    private int indexOf(Player player) {
        for (int i = 0; i < players.length; i++) {
            if (players[i] == player) {
                return i;
            }
        }
        return -1;
    }

    /** Spelernummer (1..4) van een speler. */
    private int slotOf(Player player) {
        int index = indexOf(player);
        return index >= 0 ? slots[index] : 1;
    }

    private Player playerBySlot(int slot) {
        for (int i = 0; i < players.length; i++) {
            if (slots[i] == slot) {
                return players[i];
            }
        }
        return null;
    }

    /** Wat er boven de levensbalk en in de uitslag staat. */
    private String[] playerNames() {
        String[] names = new String[players.length];
        for (int i = 0; i < players.length; i++) {
            String type = players[i].getCharacterType().toUpperCase();
            names[i] = session == null ? type : "P" + slots[i] + " " + type;
        }
        return names;
    }

    private String[] resultColors() {
        String[] colors = new String[players.length];
        for (int i = 0; i < players.length; i++) {
            colors[i] = SLOT_RESULT_COLOR[slots[i] - 1];
        }
        return colors;
    }

    // ---------------- multiplayer ----------------

    /** Spelernummer van de host: de laagste speler die nog meedoet. */
    private int hostSlot() {
        int lowest = 0;
        for (int slot : slots) {
            if (lowest == 0 || slot < lowest) {
                lowest = slot;
            }
        }
        return lowest;
    }

    /** Offline, of online de host: deze computer rekent de wereld uit. */
    private boolean simulatesWorld() {
        return session == null || hostSlot() == session.mySlot;
    }

    /** Schade, knockback en healing voor een speler op een andere computer gaan naar die computer. */
    private Player.RemoteControl remoteControlFor(int target) {
        return new Player.RemoteControl() {
            @Override
            public void sendDamage(int damage, Player.AttackType type, float direction) {
                session.net.send("D " + target + " " + damage + " " + type.ordinal() + " " + direction);
            }

            @Override
            public void sendKnockback(float direction, float force, float stunTime) {
                session.net.send("K " + target + " " + direction + " " + force + " " + stunTime);
            }

            @Override
            public void sendHeal(int amount) {
                session.net.send("H " + target + " " + amount);
            }
        };
    }

    /** @return true als het scherm gewisseld is (de host ging naar het volgende level) */
    private boolean processNetwork() {
        NetClient net = session.net;
        String line;
        while ((line = net.poll()) != null) {
            try {
                if (line.startsWith("@")) {
                    int space = line.indexOf(' ');
                    int from = Integer.parseInt(line.substring(1, space));
                    if (handlePlayerMessage(from, line.substring(space + 1))) {
                        return true;
                    }
                } else if (line.startsWith("LEAVE ")) {
                    removePlayer(Integer.parseInt(line.substring(6).trim()));
                }
            } catch (RuntimeException e) {
                Gdx.app.log("Multiplayer", "Kapot bericht genegeerd: " + line);
            }
        }
        if (net.getStatus() == NetClient.Status.FAILED) {
            networkMessage = "Connection to the server lost: " + net.getError();
            networkMessageTime = 1f;
        }
        boolean host = simulatesWorld();
        if (host && !wasHost) {
            takeOverWorld();
        }
        wasHost = host;
        return false;
    }

    /** Bericht van een andere speler ("@<van> " is er al af). */
    private boolean handlePlayerMessage(int from, String body) {
        String[] parts = body.split(" ");
        boolean host = simulatesWorld();
        switch (parts[0]) {
            case "S" -> {
                Player sender = playerBySlot(from);
                if (sender != null && sender.isRemote()) {
                    sender.applyNetworkState(parts, 1);
                }
            }
            case "W" -> {
                if (!host && from == hostSlot()) {
                    applyWorld(parts);
                }
            }
            case "D" -> {
                if (Integer.parseInt(parts[1]) == session.mySlot && localPlayer != null) {
                    localPlayer.takeDamage(Integer.parseInt(parts[2]),
                            Player.AttackType.values()[Integer.parseInt(parts[3])], Float.parseFloat(parts[4]));
                }
            }
            case "K" -> {
                if (Integer.parseInt(parts[1]) == session.mySlot && localPlayer != null) {
                    localPlayer.applyKnockback(Float.parseFloat(parts[2]), Float.parseFloat(parts[3]),
                            Float.parseFloat(parts[4]));
                }
            }
            case "H" -> {
                if (Integer.parseInt(parts[1]) == session.mySlot && localPlayer != null) {
                    localPlayer.receiveHeal(Integer.parseInt(parts[2]));
                }
            }
            case "MH" -> {
                // een andere speler raakte een vijand: de host past het toe
                Monster monster = monstersById.get(Integer.parseInt(parts[1]));
                if (host && monster != null && monster.isAlive()) {
                    hitMonster(playerBySlot(from), monster, Integer.parseInt(parts[2]), Float.parseFloat(parts[3]),
                            parts[4].equals("1"), Float.parseFloat(parts[5]));
                }
            }
            case "B" -> {
                barrageX = Float.parseFloat(parts[1]);
                barrageY = Float.parseFloat(parts[2]);
                barrageTime = 0f;
                barrageHit = false;
                barrageDealsDamage = false;   // de eigenaar stuurt de treffers zelf
            }
            case "BN" -> {
                String text = body.substring(3);
                int tab = text.indexOf('\t');
                bannerText = tab >= 0 ? text.substring(0, tab) : text;
                bannerSubText = tab >= 0 ? text.substring(tab + 1) : "";
                bannerTime = 2.8f;
            }
            case "FT" -> {
                String text = String.join(" ", java.util.Arrays.copyOfRange(parts, 4, parts.length));
                floatingTexts.add(new FloatingText(text, parts[1],
                        Float.parseFloat(parts[2]) + MathUtils.random(-12f, 12f), Float.parseFloat(parts[3])));
            }
            case "WC" -> rewardOwnPlayers();
            case "AR" -> pullIntoArena(Float.parseFloat(parts[1]), Float.parseFloat(parts[2]),
                    Float.parseFloat(parts[3]));
            case "GO" -> {
                GameApp.switchScreen(body.substring(3));   // de host gaat naar het volgende level
                return true;
            }
            default -> { }
        }
        return false;
    }

    private void sendNetwork(float delta) {
        playerSendTimer += delta;
        if (localPlayer != null && playerSendTimer >= PLAYER_SEND_INTERVAL) {
            playerSendTimer = 0f;
            StringBuilder sb = new StringBuilder("S ");
            localPlayer.writeNetworkState(sb);
            session.net.send(sb.toString());
        }
        if (simulatesWorld()) {
            worldSendTimer += delta;
            if (worldSendTimer >= WORLD_SEND_INTERVAL) {
                worldSendTimer = 0f;
                session.net.send(writeWorld());
            }
        }
    }

    private int monsterId(Monster monster) {
        Integer id = monsterIds.get(monster);
        if (id == null) {
            id = nextMonsterId++;
            monsterIds.put(monster, id);
            monstersById.put(id, monster);
        }
        return id;
    }

    /** Alles van de wereld wat de andere spelers moeten zien, als één regel tekst. */
    private String writeWorld() {
        StringBuilder sb = new StringBuilder("W ");
        int waveIndex = activeWave == null ? -1 : java.util.Arrays.asList(waves).indexOf(activeWave);
        sb.append(data.number).append(' ').append(gateOpenTime).append(' ').append(completeTime)
                .append(' ').append(waveIndex).append(' ').append(wavesCleared)
                .append(' ').append(activeWave == null ? 0 : activeWave.spawned)
                .append(' ').append(activeWave == null ? -1 : activeWave.remaining())
                .append(' ').append(arenaBoss == null ? -1 : monsterId(arenaBoss))
                .append(' ').append(arenaLeft).append(' ').append(arenaRight);
        rewards.writeNetworkState(sb);
        sb.append(' ').append(monsters.size());
        for (Monster monster : monsters) {
            sb.append(' ').append(monsterId(monster)).append(' ').append(monster.getKind().ordinal())
                    .append(' ').append(monster.getNetworkRole())
                    .append(' ').append(monster.getAreaLeft()).append(' ').append(monster.getAreaRight()).append(' ');
            monster.writeDungeonNetworkState(sb);
        }
        // vijanden die er niet meer zijn vergeten
        monsterIds.keySet().removeIf(monster -> !monsters.contains(monster));
        monstersById.values().removeIf(monster -> !monsters.contains(monster));
        sb.append(' ').append(enemyArrows.size());
        for (Monster.Projectile arrow : enemyArrows) {
            sb.append(' ').append(arrow.getX()).append(' ').append(arrow.getY()).append(' ').append(arrow.getVelocityX());
        }
        List<Integer> opened = new ArrayList<>();
        for (int i = 0; i < decor.size(); i++) {
            if (decor.get(i).opened) {
                opened.add(i);
            }
        }
        sb.append(' ').append(opened.size());
        for (int index : opened) {
            sb.append(' ').append(index);
        }
        return sb.toString();
    }

    /** Tegenhanger van writeWorld (bij de spelers die niet de host zijn). */
    private void applyWorld(String[] parts) {
        int i = 1;
        if (Integer.parseInt(parts[i++]) != data.number) {
            return;   // nog van het vorige level
        }
        float gate = Float.parseFloat(parts[i++]);
        if (gateOpenTime < 0f && gate >= 0f) {
            Sfx.GATE.play();
        }
        gateOpenTime = gate;
        float complete = Float.parseFloat(parts[i++]);
        if (completeTime < 0f || complete < 0f) {
            completeTime = complete;   // daarna loopt hij hier zelf verder
        }
        int waveIndex = Integer.parseInt(parts[i++]);
        activeWave = waveIndex >= 0 && waveIndex < waves.length ? waves[waveIndex] : null;
        wavesCleared = Integer.parseInt(parts[i++]);
        networkSpawned = Integer.parseInt(parts[i++]);
        networkRemaining = Integer.parseInt(parts[i++]);
        int arenaId = Integer.parseInt(parts[i++]);
        arenaLeft = Float.parseFloat(parts[i++]);
        arenaRight = Float.parseFloat(parts[i++]);
        i = rewards.applyNetworkState(parts, i);

        Set<Monster> seen = new HashSet<>();
        int monsterCount = Integer.parseInt(parts[i++]);
        for (int m = 0; m < monsterCount; m++) {
            int id = Integer.parseInt(parts[i++]);
            Monster.Kind kind = Monster.Kind.values()[Integer.parseInt(parts[i++])];
            int role = Integer.parseInt(parts[i++]);
            float areaLeft = Float.parseFloat(parts[i++]);
            float areaRight = Float.parseFloat(parts[i++]);
            Monster monster = monstersById.get(id);
            if (monster == null) {
                monster = Monster.networkCopy(kind, role, 0f, 0f, areaLeft, areaRight);
                monstersById.put(id, monster);
                monsterIds.put(monster, id);
                monsters.add(monster);
            }
            i = monster.applyDungeonNetworkState(parts, i);
            seen.add(monster);
        }
        monsters.removeIf(monster -> !seen.contains(monster));
        monsterIds.keySet().removeIf(monster -> !seen.contains(monster));
        monstersById.values().removeIf(monster -> !seen.contains(monster));
        arenaBoss = arenaId >= 0 ? monstersById.get(arenaId) : null;

        enemyArrows.clear();
        int arrowCount = Integer.parseInt(parts[i++]);
        for (int a = 0; a < arrowCount; a++) {
            enemyArrows.add(Monster.visualProjectile(Float.parseFloat(parts[i++]), Float.parseFloat(parts[i++]),
                    Float.parseFloat(parts[i++])));
        }
        int openedCount = Integer.parseInt(parts[i++]);
        for (int c = 0; c < openedCount; c++) {
            int index = Integer.parseInt(parts[i++]);
            if (index >= 0 && index < decor.size()) {
                decor.get(index).opened = true;
            }
        }
    }

    /** Een speler is weg: niet meer tekenen. Was hij de host, dan neemt de volgende het over. */
    private void removePlayer(int slot) {
        int index = -1;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) {
                index = i;
            }
        }
        if (index < 0 || slot == session.mySlot) {
            return;
        }
        int count = players.length - 1;
        Player[] newPlayers = new Player[count];
        int[] newSlots = new int[count];
        float[] newSafeX = new float[count];
        int[] newHealth = new int[count];
        boolean[] newDown = new boolean[count];
        for (int i = 0, j = 0; i < players.length; i++) {
            if (i != index) {
                newPlayers[j] = players[i];
                newSlots[j] = slots[i];
                newSafeX[j] = lastSafeX[i];
                newHealth[j] = lastHealth[i];
                newDown[j] = down[i];
                j++;
            }
        }
        players = newPlayers;
        slots = newSlots;
        lastSafeX = newSafeX;
        lastHealth = newHealth;
        down = newDown;
        networkMessage = "P" + slot + " left the game";
        networkMessageTime = 5f;
    }

    /** De host is weg en deze computer is nu de host: de kopieën worden echte vijanden. */
    private void takeOverWorld() {
        for (Monster monster : monsters) {
            monster.becomeSimulated();
        }
        if (activeWave != null) {
            activeWave.spawned = Math.min(networkSpawned, activeWave.spawns.length);
            activeWave.members.clear();
            for (Monster monster : monsters) {
                if (!monster.isStationed() && monster.isAlive()) {
                    activeWave.members.add(monster);
                }
            }
            activeWave.spawnTimer = SPAWN_INTERVAL;
        }
        networkRemaining = -1;
        for (int i = 0; i < players.length; i++) {
            lastHealth[i] = players[i].getHealth();
        }
        networkMessage = "The host left - you are now the host";
        networkMessageTime = 5f;
    }
}
