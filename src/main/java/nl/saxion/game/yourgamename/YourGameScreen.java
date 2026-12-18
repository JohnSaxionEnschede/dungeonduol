package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.game.network.NetClient;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

import java.util.ArrayList;
import java.util.List;

public class YourGameScreen extends ScalableGameScreen {
    private static final float LEVEL_WIDTH = 5000f;
    private static final float GROUND_Y = 120f;
    private static final float PLATFORM_X = 570f;
    private static final float PLATFORM_Y = 250f;
    private static final float PLATFORM_WIDTH = 270f;
    private static final float HEALTH_BAR_WIDTH = 300f;
    private static final float HEALTH_BAR_HEIGHT = 24f;
    private static final float HEALTH_BAR_MARGIN = 35f;
    private static final float HEALTH_BAR_GAP = 20f;
    /** Kleur van de healthbar per spelernummer (P1 t/m P4). */
    private static final String[] PLAYER_COLORS = {"green-500", "red-500", "sky-500", "amber-500"};
    private static final int MAX_PLAYERS = 4;

    // Multiplayer: hoe vaak per seconde we onze toestand versturen
    private static final float PLAYER_SEND_INTERVAL = 1f / 30f;
    private static final float SKELETON_SEND_INTERVAL = 1f / 20f;

    // Alle spelers in dit spel, met hun spelernummer (1..4) op dezelfde plek
    private final List<Player> players = new ArrayList<>();
    private final List<Integer> playerNumbers = new ArrayList<>();
    private final Player[] bySlot = new Player[MAX_PLAYERS];   // online: speler per slot, null = niet (meer) mee
    private final NetClient net;    // null = offline (twee spelers op één toetsenbord)
    private final int mySlot;       // online: jouw spelernummer
    private Player localPlayer;     // online: de speler die deze computer bestuurt
    private float playerSendTimer;
    private float skeletonSendTimer;
    private String networkMessage = "";
    private final PauseMenu pauseMenu = new PauseMenu();
    private static final float[] SKELETON_SPAWNS = {900f, 1800f, 3000f};
    private final Monster[] greatswordSkeletons = new Monster[SKELETON_SPAWNS.length];
    private static final float SHIELD_BASH_STUN_TIME = 1.0f;   // hoe lang een skeleton gestund is
    private static final float BARRAGE_FRAME_TIME = 0.07f;   // 14 plaatjes ≈ 1 sec
    private static final int BARRAGE_DAMAGE = 30;
    private static final float BARRAGE_RADIUS = 120f;   // hoe breed de pijlenregen is
    private float barrageTime = -1f;                          // -1 = geen barrage bezig
    private float barrageX;
    private boolean barrageHit;
    private Monster barrageTarget;
    private boolean barrageDealsDamage;

    /** Offline: knight (WASD) en archer (pijltjes) op één toetsenbord. */
    public YourGameScreen() {
        super(1280, 720);
        this.net = null;
        this.mySlot = 0;
        addPlayer(createPlayer("knight", 120f, true), 1);
        addPlayer(createPlayer("archer", 660f, false), 2);
    }

    /**
     * Online: elke computer bestuurt één speler met de toetsen van speler 1 (WASD...).
     * roster[slot - 1] = gekozen karakter (index in CharacterCatalog) of -1 als dat slot niet meedoet.
     */
    public YourGameScreen(NetClient net, int mySlot, int[] roster) {
        super(1280, 720);
        this.net = net;
        this.mySlot = mySlot;
        for (int slot = 1; slot <= MAX_PLAYERS; slot++) {
            CharacterCatalog.Entry entry = CharacterCatalog.get(roster[slot - 1]);
            if (!entry.isAvailable()) {
                continue;   // doet niet mee (of nog geen speelbaar karakter)
            }
            Player player = createPlayer(entry.type(), 120f + (slot - 1) * 180f, true);
            addPlayer(player, slot);
            bySlot[slot - 1] = player;
            if (slot == mySlot) {
                localPlayer = player;
            }
        }
    }

    private void addPlayer(Player player, int number) {
        players.add(player);
        playerNumbers.add(number);
    }

    /** Maakt een speler met de toetsen van speler 1 (WASD...) of speler 2 (pijltjes + numpad). */
    public static Player createPlayer(String type, float spawnX, boolean player1Keys) {
        if (player1Keys) {
            return new Player(
                    new CharacterStats(type), spawnX, Input.Keys.A, Input.Keys.D, Input.Keys.W,
                    Input.Keys.Q, Input.Keys.SHIFT_LEFT, Input.Keys.S,
                    Input.Keys.SPACE, Input.Keys.B, Input.Keys.C, Input.Keys.V,
                    Input.Keys.H, Input.Keys.X, Input.Keys.R, true
            );
        }
        return new Player(
                new CharacterStats(type), spawnX, Input.Keys.LEFT, Input.Keys.RIGHT, Input.Keys.UP,
                Input.Keys.NUMPAD_DOT, Input.Keys.NUMPAD_ENTER, Input.Keys.DOWN,
                Input.Keys.NUMPAD_1, Input.Keys.NUMPAD_2, Input.Keys.NUMPAD_3, Input.Keys.NUMPAD_6,
                Input.Keys.U, Input.Keys.I, Input.Keys.O, false
        );
    }

    private boolean isOnline() {
        return net != null;
    }

    /** Spelernummer van de host: de laagste speler die nog meedoet. Die rekent de vijanden uit. */
    private int hostSlot() {
        for (int slot = 1; slot <= MAX_PLAYERS; slot++) {
            if (bySlot[slot - 1] != null) {
                return slot;
            }
        }
        return 0;
    }

    /** Offline of host: deze computer rekent de skeletons uit. */
    private boolean simulatesSkeletons() {
        return net == null || hostSlot() == mySlot;
    }

    private int numberOf(Player player) {
        return playerNumbers.get(players.indexOf(player));
    }

    @Override
    public void show() {
        for (Player player : players) {
            player.reset(GROUND_Y);
        }
        barrageTime = -1f;
        if (isOnline()) {
            for (int slot = 1; slot <= MAX_PLAYERS; slot++) {
                Player player = bySlot[slot - 1];
                if (player != null && slot != mySlot) {
                    player.setRemoteControl(remoteControlFor(slot));
                }
            }
            networkMessage = "";
        }
        for (int i = 0; i < SKELETON_SPAWNS.length; i++) {
            greatswordSkeletons[i] = new Monster(Monster.Kind.GREATSWORD_SKELETON, SKELETON_SPAWNS[i], GROUND_Y);
        }
        pauseMenu.reset(getWorldHeight());
        getWorldCamera().position.set(getWorldWidth() / 2f, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();

        PlayerAssets.load();
        Monster.loadAssets();

        GameApp.addFont("archerHudFont", "fonts/basic.ttf", 18, true);
        GameApp.addFont("pauseMenuFont", "fonts/basic.ttf", 32, true);
        GameApp.addFont("pauseTitleFont", "fonts/basic.ttf", 64, true);
    }

    /** Schade, knockback en healing voor een speler op een andere computer gaan naar die computer. */
    private Player.RemoteControl remoteControlFor(int target) {
        return new Player.RemoteControl() {
            @Override
            public void sendDamage(int damage, Player.AttackType type, float direction) {
                net.send("D " + target + " " + damage + " " + type.ordinal() + " " + direction);
            }

            @Override
            public void sendKnockback(float direction, float force, float stunTime) {
                net.send("K " + target + " " + direction + " " + force + " " + stunTime);
            }

            @Override
            public void sendHeal(int amount) {
                net.send("H " + target + " " + amount);
            }
        };
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE) && anyPlayerAlive()) {
            pauseMenu.toggle(getWorldHeight());
        }
        if (GameApp.isKeyJustPressed(Input.Keys.F)){
            GameApp.switchScreen("Level1");
            return;
        }

        if (isOnline()) {
            processNetworkMessages();
        }

        pauseMenu.update(delta);
        if (!pauseMenu.isPaused() && pauseMenu.getOverlayAlpha() <= 0.01f) {
            for (Player player : players) {
                updatePlayer(player, delta);
            }
            for (Player player : players) {
                if (player.consumeHealRequest()) {
                    // een potion geneest de dichtstbijzijnde andere speler die nog leeft
                    Player target = nearestOtherLivingPlayer(player);
                    if (target != null) {
                        target.receiveHeal(Player.HEAL_AMOUNT);
                    }
                }
            }
            if (simulatesSkeletons()) {
                Player[] targets = players.toArray(new Player[0]);
                for (Monster skeleton : greatswordSkeletons) {
                    skeleton.update(delta, targets, new ArrayList<>());   // geen boogschutters hier
                    skeleton.clampX(30f, LEVEL_WIDTH - 30f);
                }
                for (int i = 0; i < greatswordSkeletons.length; i++) {
                    for (int j = i + 1; j < greatswordSkeletons.length; j++) {
                        greatswordSkeletons[i].separateFrom(greatswordSkeletons[j]);
                    }
                }
            }
            for (Player player : players) {
                if (player.consumeBarrageRequest()) {
                    startBarrage(player);
                }
            }
            updateBarrage(delta);
            handleSkeletonArrowHits();
        } else {
            for (Player player : players) {
                if (player.getHealth() == 0) {
                    player.updateDeathAnimation(delta);
                }
                if (player.isRemote()) {
                    player.update(delta, GROUND_Y, PLATFORM_X, PLATFORM_Y, PLATFORM_WIDTH, LEVEL_WIDTH);
                }
            }
        }

        if (isOnline()) {
            sendNetworkState(delta);
        }

        if (allPlayersDead()) {
            Deathscreen.retryScreen = isOnline() ? "OnlineLobby" : "YourGameScreen";
            GameApp.switchScreen("DeathScreen");
            return;
        }

        updateCamera();
        drawWorld();
        drawPlayersAndHud();

        if (pauseMenu.getOverlayAlpha() > 0.01f) {
            PauseMenu.Action action = pauseMenu.render(
                    delta,
                    getWorldCamera().position.x,
                    getWorldHeight() / 2f,
                    getWorldWidth(),
                    getWorldHeight(),
                    getMouseX(),
                    getMouseY()
            );
            handlePauseMenuAction(action);
        }
    }

    private boolean anyPlayerAlive() {
        for (Player player : players) {
            if (player.getHealth() > 0) {
                return true;
            }
        }
        return false;
    }

    private boolean allPlayersDead() {
        for (Player player : players) {
            if (player.getHealth() > 0 || !player.isDeathAnimationFinished()) {
                return false;
            }
        }
        return !players.isEmpty();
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

    private void updatePlayer(Player player, float delta) {
        player.update(delta, GROUND_Y, PLATFORM_X, PLATFORM_Y, PLATFORM_WIDTH, LEVEL_WIDTH);
        player.updateArrows(delta, LEVEL_WIDTH);
    }

    private void handleSkeletonArrowHits() {
        for (Player player : players) {
            if (player.isRemote()) {
                continue;   // die computer controleert zijn eigen treffers
            }
            for (int index = 0; index < greatswordSkeletons.length; index++) {
                Monster skeleton = greatswordSkeletons[index];
                if (skeleton.getHealth() <= 0) {
                    continue;
                }
                int meleeDamage = player.tryMeleeHit(skeleton, skeleton.getX());
                if (meleeDamage > 0) {
                    damageSkeleton(index, meleeDamage,
                            skeleton.getX() < player.getX() ? -1f : 1f,
                            player.isShieldBashing() ? SHIELD_BASH_STUN_TIME : 0f);
                }
                for (Player.Arrow arrow : new ArrayList<>(player.getArrows())) {
                    if (!arrow.hasHit(skeleton)
                            && Math.abs(arrow.getX() - skeleton.getX()) <= 55f
                            && Math.abs(arrow.getY() - skeleton.getBodyY()) <= 40f) {
                        damageSkeleton(index, arrow.isPiercing() ? 25 : 15,
                                Math.signum(arrow.getVelocityX()), 0f);
                        if (arrow.registerHit(skeleton)) {
                            player.consumeArrow(arrow);
                            break;
                        }
                    }
                }
            }
        }
    }

    private Monster findNearestSkeleton(float fromX) {
        Monster nearest = null;
        for (Monster skeleton : greatswordSkeletons) {
            if (skeleton.getHealth() > 0
                    && (nearest == null
                    || Math.abs(skeleton.getX() - fromX) < Math.abs(nearest.getX() - fromX))) {
                nearest = skeleton;
            }
        }
        return nearest;
    }

    private void startBarrage(Player caster) {
        Monster target = findNearestSkeleton(caster.getX());
        if (target == null) {
            return;              // geen levende skeleton: niets doen
        }
        barrageTarget = target;
        barrageX = target.getX();
        barrageTime = 0f;
        barrageHit = false;
        barrageDealsDamage = true;
        if (isOnline()) {
            // de andere spelers zien de pijlenregen ook (alleen het plaatje)
            net.send("B " + java.util.Arrays.asList(greatswordSkeletons).indexOf(target) + " " + barrageX);
        }
    }

    /** Schade aan een skeleton: offline/host direct, anders naar de host sturen. */
    private void damageSkeleton(int index, int damage, float direction, float stunTime) {
        if (simulatesSkeletons()) {
            Monster skeleton = greatswordSkeletons[index];
            skeleton.takeDamage(damage, direction, false);
            if (stunTime > 0f) {
                skeleton.stun(stunTime);
            }
        } else {
            net.send("SH " + index + " " + damage + " " + direction + " " + stunTime);
        }
    }

    // ---------------- Multiplayer ----------------

    private void processNetworkMessages() {
        String line;
        while ((line = net.poll()) != null) {
            String[] parts = line.split(" ");
            try {
                if (parts[0].startsWith("@")) {
                    handlePlayerMessage(Integer.parseInt(parts[0].substring(1)), parts);
                } else if (parts[0].equals("LEAVE")) {
                    int slot = Integer.parseInt(parts[1]);
                    if (removePlayer(slot)) {
                        networkMessage = "Speler " + slot + " heeft het spel verlaten";
                    }
                }
            } catch (RuntimeException e) {
                Gdx.app.log("Multiplayer", "Kapot bericht genegeerd: " + line);
            }
        }
        if (net.getStatus() == NetClient.Status.FAILED) {
            networkMessage = "Verbinding met de server verbroken: " + net.getError();
        }
    }

    /** Bericht van een andere speler: "@<van> <soort> ...". */
    private void handlePlayerMessage(int from, String[] parts) {
        switch (parts[1]) {
            case "S" -> {
                Player sender = bySlot[from - 1];
                if (sender != null && sender.isRemote()) {
                    sender.applyNetworkState(parts, 2);
                }
            }
            case "E" -> {
                if (!simulatesSkeletons()) {
                    int i = 2;
                    for (Monster skeleton : greatswordSkeletons) {
                        i = skeleton.applyNetworkState(parts, i);
                    }
                }
            }
            case "D" -> {
                if (Integer.parseInt(parts[2]) == mySlot) {
                    localPlayer.takeDamage(Integer.parseInt(parts[3]),
                            Player.AttackType.values()[Integer.parseInt(parts[4])],
                            Float.parseFloat(parts[5]));
                }
            }
            case "K" -> {
                if (Integer.parseInt(parts[2]) == mySlot) {
                    localPlayer.applyKnockback(Float.parseFloat(parts[3]),
                            Float.parseFloat(parts[4]), Float.parseFloat(parts[5]));
                }
            }
            case "H" -> {
                if (Integer.parseInt(parts[2]) == mySlot) {
                    localPlayer.receiveHeal(Integer.parseInt(parts[3]));
                }
            }
            case "SH" -> {
                if (simulatesSkeletons()) {
                    damageSkeleton(Integer.parseInt(parts[2]), Integer.parseInt(parts[3]),
                            Float.parseFloat(parts[4]), Float.parseFloat(parts[5]));
                }
            }
            case "B" -> {
                int index = Integer.parseInt(parts[2]);
                if (index >= 0 && index < greatswordSkeletons.length) {
                    barrageTarget = greatswordSkeletons[index];
                    barrageX = Float.parseFloat(parts[3]);
                    barrageTime = 0f;
                    barrageHit = false;
                    barrageDealsDamage = false;
                }
            }
            default -> { }
        }
    }

    /** Een speler is weg: niet meer tekenen. Was hij de host, dan neemt de volgende het over. */
    private boolean removePlayer(int slot) {
        if (slot < 1 || slot > MAX_PLAYERS || slot == mySlot || bySlot[slot - 1] == null) {
            return false;
        }
        int index = players.indexOf(bySlot[slot - 1]);
        players.remove(index);
        playerNumbers.remove(index);
        bySlot[slot - 1] = null;
        return true;
    }

    private void sendNetworkState(float delta) {
        playerSendTimer += delta;
        if (playerSendTimer >= PLAYER_SEND_INTERVAL) {
            playerSendTimer = 0f;
            StringBuilder sb = new StringBuilder("S ");
            localPlayer.writeNetworkState(sb);
            net.send(sb.toString());
        }
        if (simulatesSkeletons()) {
            skeletonSendTimer += delta;
            if (skeletonSendTimer >= SKELETON_SEND_INTERVAL) {
                skeletonSendTimer = 0f;
                StringBuilder sb = new StringBuilder("E");
                for (Monster skeleton : greatswordSkeletons) {
                    sb.append(' ');
                    skeleton.writeNetworkState(sb);
                }
                net.send(sb.toString());
            }
        }
    }

    private void updateBarrage(float delta) {
        if (barrageTime < 0f) {
            return;
        }
        barrageTime += delta;
        // plaatje 4: de pijlen raken de grond
        if (!barrageHit && barrageTime >= 4 * BARRAGE_FRAME_TIME) {
            barrageHit = true;
            for (int index = 0; index < greatswordSkeletons.length && barrageDealsDamage; index++) {
                Monster skeleton = greatswordSkeletons[index];
                if (skeleton.getHealth() > 0
                        && Math.abs(skeleton.getX() - barrageX) <= BARRAGE_RADIUS) {
                    damageSkeleton(index, BARRAGE_DAMAGE, 0f, 0f);
                }
            }
        }
        if (barrageTime >= 14 * BARRAGE_FRAME_TIME) {
            barrageTime = -1f;   // klaar
        }
    }

    private void drawWorld() {
        float cameraLeft = getWorldCamera().position.x - getWorldWidth() / 2f;
        float cameraBottom = getWorldCamera().position.y - getWorldHeight() / 2f;
        GameApp.clearScreen("slate-900");
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(cameraLeft, GROUND_Y, getWorldWidth(), getWorldHeight() - GROUND_Y, "slate-800");

        int firstBrickColumn = (int) Math.floor(cameraLeft / 160f) - 1;
        int lastBrickColumn = (int) Math.ceil((cameraLeft + getWorldWidth()) / 160f);
        int firstBrickRow = (int) Math.floor(GROUND_Y / 80f);
        int lastBrickRow = (int) Math.ceil((cameraBottom + getWorldHeight()) / 80f);
        for (int row = firstBrickRow; row < lastBrickRow; row++) {
            for (int column = firstBrickColumn; column <= lastBrickColumn; column++) {
                float brickX = column * 160f + (row % 2 == 0 ? 0f : -80f);
                float brickY = row * 80f;
                GameApp.drawRect(brickX + 3f, brickY + 3f, 154f, 74f, "slate-700");
                GameApp.drawRect(brickX + 6f, brickY + 6f, 148f, 68f, "slate-800");
            }
        }

        GameApp.drawRect(cameraLeft, GROUND_Y, getWorldWidth(), 22f, "slate-600");
        GameApp.drawRect(cameraLeft, GROUND_Y, getWorldWidth(), 8f, "slate-500");
        GameApp.drawRect(0f, 0f, LEVEL_WIDTH, GROUND_Y, "amber-900");
        GameApp.drawRect(0f, GROUND_Y - 16f, LEVEL_WIDTH, 16f, "slate-700");
        GameApp.drawRect(0f, GROUND_Y - 22f, LEVEL_WIDTH, 6f, "slate-500");

        GameApp.drawRect(PLATFORM_X, PLATFORM_Y - 18f, PLATFORM_WIDTH, 18f, "slate-700");
        GameApp.drawRect(PLATFORM_X - 8f, PLATFORM_Y, PLATFORM_WIDTH + 16f, 18f, "slate-600");
        GameApp.drawRect(PLATFORM_X - 8f, PLATFORM_Y + 14f, PLATFORM_WIDTH + 16f, 6f, "slate-500");
        GameApp.drawRect(PLATFORM_X + 34f, PLATFORM_Y - 48f, 14f, 30f, "slate-700");
        GameApp.drawRect(PLATFORM_X + PLATFORM_WIDTH - 48f, PLATFORM_Y - 48f, 14f, 30f, "slate-700");

        float firstTorchX = Math.max(240f,
                (float) Math.floor((cameraLeft - 240f) / 480f) * 480f + 240f);
        for (float torchX = firstTorchX;
             torchX < cameraLeft + getWorldWidth() + 240f && torchX < LEVEL_WIDTH;
             torchX += 480f) {
            GameApp.drawRect(torchX, GROUND_Y + 320f, 12f, 48f, "amber-800");
            GameApp.drawRect(torchX - 7f, GROUND_Y + 360f, 26f, 26f, "orange-500");
            GameApp.drawRect(torchX - 2f, GROUND_Y + 365f, 16f, 16f, "amber-200");
        }
        GameApp.endShapeRendering();
    }

    private void drawPlayersAndHud() {
        float cameraLeft = getWorldCamera().position.x - getWorldWidth() / 2f;
        float cameraBottom = getWorldCamera().position.y - getWorldHeight() / 2f;
        float cameraRight = cameraLeft + getWorldWidth();

        GameApp.startSpriteRendering();
        for (Monster skeleton : greatswordSkeletons) {
            skeleton.draw();
        }
        // aparte barage
        if (barrageTime >= 0f) {
            int frame = Math.min((int) (barrageTime / BARRAGE_FRAME_TIME), 13);
            GameApp.drawSpritesheetFrameCentered("archerBarrage", 0, frame,
                    barrageX, barrageTarget.getSpriteY() + 10f,
                    Player.SPRITE_SIZE, Player.SPRITE_SIZE, 0f, false, false);
        }
        for (Player player : players) {
            drawPlayer(player);
        }
        if (isOnline()) {
            GameApp.drawText("archerHudFont", "ONLINE - jij bent P" + mySlot
                            + " (" + localPlayer.characterType.toUpperCase() + ")"
                            + "   A/D move  W jump  SPACE/muis attack  B heavy  C/V ability  Q heal",
                    cameraLeft + 20f, cameraBottom + getWorldHeight() - 150f, "white");
            if (!networkMessage.isEmpty()) {
                GameApp.drawText("archerHudFont", networkMessage,
                        cameraLeft + 20f, cameraBottom + getWorldHeight() - 176f, "red-400");
            }
        } else {
            GameApp.drawText("archerHudFont", "P1: A/D move  W jump  SPACE shoot  SHIFT heavy  Q piercing",
                    cameraLeft + 20f, cameraBottom + getWorldHeight() - 92f, "white");
            GameApp.drawText("archerHudFont", "P2: LEFT/RIGHT move  UP jump  J shoot  K heavy  L piercing",
                    cameraLeft + 20f, cameraBottom + getWorldHeight() - 118f, "white");
            GameApp.drawText("archerHudFont", "P1 H: -10 HP / X: death / R: respawn     P2 U: -10 HP / I: death / O: respawn",
                    cameraLeft + 20f, cameraBottom + getWorldHeight() - 144f, "amber-200");
        }
        StringBuilder labels = new StringBuilder();
        for (Player player : players) {
            labels.append("P").append(numberOf(player)).append(": ").append(player.getAnimationLabel()).append("   ");
        }
        GameApp.drawText("archerHudFont", labels.toString().trim(),
                getWorldCamera().position.x - 90f * players.size(), GROUND_Y + 18f, "white");
        GameApp.drawText("archerHudFont", "WORLD",
                getWorldCamera().position.x - 30f, cameraBottom + 18f, "white");
        GameApp.endSpriteRendering();

        drawHealthBars(cameraLeft, cameraRight, cameraBottom);
    }

    private void drawPlayer(Player player) {
        GameApp.drawSpritesheetFrameCentered(
                player.getAnimationSpritesheet(),
                0,
                player.getAnimationFrame(),
                player.getX(),
                player.getSpriteY(),
                Player.SPRITE_SIZE,
                Player.SPRITE_SIZE,
                0f,
                player.isFacingLeft(),
                false
        );
        for (Player.Arrow arrow : player.getArrows()) {
            GameApp.drawTextureCentered(
                    "piercingArrow",
                    arrow.getX(),
                    arrow.getY(),
                    arrow.isPiercing() ? 82f : 64f,
                    arrow.isPiercing() ? 30f : 24f,
                    arrow.getVelocityX() < 0f ? 180f : 0f,
                    false,
                    false
            );
        }
        if (player.hasHealEffect()) {
            GameApp.drawSpritesheetFrameCentered("healPotion", 0, player.getHealPotionFrame(),
                    player.getX(), player.getSpriteY(),
                    Player.SPRITE_SIZE, Player.SPRITE_SIZE, 0f, false, false);
            if (player.hasHealGlow()) {
                GameApp.drawSpritesheetFrameCentered("healGlow", 0, player.getHealGlowFrame(),
                        player.getX(), player.getSpriteY(),
                        Player.SPRITE_SIZE, Player.SPRITE_SIZE, 0f, false, false);
            }
        }
        if (player.hasStunStars()) {
            GameApp.drawSpritesheetFrameCentered("stunStars", 0, player.getStunStarsFrame(),
                    player.getX(), player.getSpriteY() + 50f,
                    Player.SPRITE_SIZE, Player.SPRITE_SIZE, 0f, false, false);
        }
    }

    /** x-positie van de healthbar van speler nummer i (van links naar rechts verdeeld). */
    private float healthBarX(int i, float cameraLeft, float barWidth) {
        int count = players.size();
        if (count <= 1) {
            return cameraLeft + HEALTH_BAR_MARGIN;
        }
        float room = getWorldWidth() - 2f * HEALTH_BAR_MARGIN - barWidth;
        return cameraLeft + HEALTH_BAR_MARGIN + room * i / (count - 1);
    }

    private void drawHealthBars(float cameraLeft, float cameraRight, float cameraBottom) {
        float barY = cameraBottom + getWorldHeight() - HEALTH_BAR_MARGIN - HEALTH_BAR_HEIGHT;
        int count = players.size();
        float barWidth = Math.min(HEALTH_BAR_WIDTH,
                (getWorldWidth() - 2f * HEALTH_BAR_MARGIN - (count - 1) * HEALTH_BAR_GAP) / Math.max(1, count));

        GameApp.startShapeRenderingFilled();
        for (int i = 0; i < count; i++) {
            Player player = players.get(i);
            float barX = healthBarX(i, cameraLeft, barWidth);
            GameApp.drawRect(barX, barY, barWidth, HEALTH_BAR_HEIGHT, "slate-950");
            GameApp.drawRect(barX + 2f, barY + 2f,
                    (barWidth - 4f) * player.getHealth() / player.getMaxHealth(),
                    HEALTH_BAR_HEIGHT - 4f, PLAYER_COLORS[(playerNumbers.get(i) - 1) % PLAYER_COLORS.length]);
        }
        for (Monster skeleton : greatswordSkeletons) {
            if (skeleton.getHealth() <= 0) {
                continue;
            }
            float skeletonBarWidth = 100f;
            float skeletonBarX = skeleton.getX() - skeletonBarWidth / 2f;
            float skeletonBarY = GROUND_Y + 130f;
            GameApp.drawRect(skeletonBarX, skeletonBarY, skeletonBarWidth, 10f, "slate-950");
            GameApp.drawRect(skeletonBarX + 2f, skeletonBarY + 2f,
                    (skeletonBarWidth - 4f) * skeleton.getHealth() / skeleton.getMaxHealth(),
                    6f, "red-500");
        }
        for (Player player : players) {
            drawHealHoldBar(player);
        }
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        for (int i = 0; i < count; i++) {
            Player player = players.get(i);
            float barX = healthBarX(i, cameraLeft, barWidth);
            GameApp.drawText("archerHudFont", "PLAYER " + playerNumbers.get(i) + "  "
                            + player.getHealth() + " / " + player.getMaxHealth(),
                    barX, barY - 8f, "white");
            // potion-logo met het aantal potions
            Player.drawPotionIcon(barX + 14f, barY - 50f, 32f);
            GameApp.drawText("archerHudFont", "x " + player.getPotions(), barX + 36f, barY - 42f, "white");
        }
        GameApp.endSpriteRendering();
    }

    private void drawHealHoldBar(Player player) {
        float progress = player.getHealHoldProgress();
        if (progress <= 0f) {
            return;
        }
        float barWidth = 80f;
        float barX = player.getX() - barWidth / 2f;
        float barY = player.getSpriteY() + 110f;
        GameApp.drawRect(barX, barY, barWidth, 10f, "slate-950");
        GameApp.drawRect(barX + 2f, barY + 2f, (barWidth - 4f) * progress, 6f, "green-400");
    }

    private void updateCamera() {
        float halfViewportWidth = getWorldWidth() / 2f;
        // online volgt de camera je eigen speler, offline het midden tussen de spelers
        float cameraTargetX;
        if (isOnline()) {
            cameraTargetX = localPlayer.getX();
        } else {
            float sum = 0f;
            for (Player player : players) {
                sum += player.getX();
            }
            cameraTargetX = sum / players.size();
        }
        float cameraX = MathUtils.clamp(cameraTargetX, halfViewportWidth, LEVEL_WIDTH - halfViewportWidth);
        getWorldCamera().position.set(cameraX, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();
    }

    private void handlePauseMenuAction(PauseMenu.Action action) {
        switch (action) {
            case NONE, RESUME -> {
            }
            // online: terug naar het karakterscherm (nieuwe lobby)
            case RESTART -> GameApp.switchScreen(isOnline() ? "OnlineLobby" : "YourGameScreen");
            case MAIN_MENU -> GameApp.switchScreen("MainMenuScreen");
            case EXIT -> Gdx.app.exit();
        }
    }

    @Override
    public void hide() {
        if (isOnline()) {
            net.close();   // het online potje is voorbij
        }
        PlayerAssets.dispose();
        Monster.disposeAssets();

        GameApp.disposeFont("archerHudFont");
        GameApp.disposeFont("pauseMenuFont");
        GameApp.disposeFont("pauseTitleFont");
    }
}
