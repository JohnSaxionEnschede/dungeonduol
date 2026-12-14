package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

import java.util.ArrayList;

public class YourGameScreen extends ScalableGameScreen {
    private static final float LEVEL_WIDTH = Level.WIDTH;

    // Tiles are 16x16 pixels. 16 * 3 = 48, so every tile is drawn at an exact 3x scale
    // (no uneven pixels). Everything that sits on the tile grid is a multiple of TILE.
    private static final float TILE = 48f;
    private static final float PIXEL = TILE / 16f;       // one sprite pixel on screen (3)
    private static final float GROUND_Y = Level.GROUND_Y;

    private static final float HEALTH_BAR_WIDTH = 300f;
    private static final float HEALTH_BAR_HEIGHT = 24f;
    private static final float HEALTH_BAR_MARGIN = 35f;

    // Put the PNGs in assets/sprites/tiles/ (next to your sprites/archer folder)
    private static final String TILE_FOLDER = "sprites/tiles/";
    // {name used in code, file name without .png}
    private static final String[][] TILE_TEXTURES = {
            {"crystalBlue", "crystal_blue"},
            {"crystalPurple", "crystal_purple"},
            {"hangingVines", "hanging_vines"},
            {"mossyBrick", "mossy_brick"},
            {"platformCrystalUnderside", "platform_crystal_underside"},
            {"platformLeft", "platform_left"},
            {"platformMiddle", "platform_middle"},
            {"platformRight", "platform_right"},
            {"spikeTrap", "spike_trap"},
            {"stoneArch", "stone_arch"},
            {"stoneBrick", "stone_brick"},
            {"stoneCracked", "stone_cracked"},
            {"stoneFloorEdge", "stone_floor_edge"},
            {"stonePillar", "stone_pillar"},
            {"stoneRock", "stone_rock"}
    };

    private final Player player1 = new Player(
            new CharacterStats("knight"), 120f, Input.Keys.A, Input.Keys.D, Input.Keys.W,
            Input.Keys.Q, Input.Keys.SHIFT_LEFT, Input.Keys.S,
            Input.Keys.SPACE, Input.Keys.B, Input.Keys.C, Input.Keys.V,
            Input.Keys.H, Input.Keys.X, Input.Keys.R, true
    );
    private final Player player2 = new Player(
            new CharacterStats("archer"), 660f, Input.Keys.LEFT, Input.Keys.RIGHT, Input.Keys.UP,
            Input.Keys.NUMPAD_DOT, Input.Keys.NUMPAD_ENTER, Input.Keys.DOWN,
            Input.Keys.NUMPAD_1, Input.Keys.NUMPAD_2, Input.Keys.NUMPAD_3, Input.Keys.NUMPAD_6,
            Input.Keys.U, Input.Keys.I, Input.Keys.O, false
    );
    private final PauseMenu pauseMenu = new PauseMenu();
    private final GreatswordSkeleton greatswordSkeleton = new GreatswordSkeleton(4500f);

    public YourGameScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        player1.reset(GROUND_Y);
        player2.reset(GROUND_Y);
        greatswordSkeleton.reset(4500f);
        pauseMenu.reset(getWorldHeight());
        getWorldCamera().position.set(getWorldWidth() / 2f, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();

        // level tiles (Nearest filter keeps pixel art sharp when scaled up)
        for (String[] tile : TILE_TEXTURES) {
            GameApp.addTexture(tile[0], TILE_FOLDER + tile[1] + ".png",
                    Texture.TextureFilter.Nearest);
        }

        // archer
        GameApp.addSpriteSheet("archerIdle", "sprites/archer/Archer_Idle.png", 100, 100);
        GameApp.addSpriteSheet("archerWalk", "sprites/archer/Archer_Walk.png", 100, 100);
        GameApp.addSpriteSheet("archerLightAttack", "sprites/archer/Archer_Attack01.png", 100, 100);
        GameApp.addSpriteSheet("archerHeavyAttack", "sprites/archer/Archer_Attack02.png", 100, 100);
        GameApp.addSpriteSheet("archerDash", "sprites/archer/Archer_Dash.png", 100, 100);
        GameApp.addSpriteSheet("archerHurt", "sprites/archer/Archer_Hurt.png", 100, 100);
        GameApp.addSpriteSheet("archerDeath", "sprites/archer/Archer_Death.png", 100, 100);
        GameApp.addSpriteSheet("archerAbility1", "sprites/archer/Archer_FireBow.png", 100, 100);
        GameApp.addSpriteSheet("archerAbility2", "sprites/archer/Archer_Airstrike.png", 100, 100);
        GameApp.addTexture("piercingArrow", "sprites/archer/Arrow02.png",
                Texture.TextureFilter.Nearest);

        // knight
        GameApp.addSpriteSheet("knightIdle", "sprites.knight/Knight_Idle.png", 100, 100);
        GameApp.addSpriteSheet("knightWalk", "sprites.knight/Knight_Walk.png", 100, 100);
        GameApp.addSpriteSheet("knightLightAttack", "sprites.knight/Knight_Attack01.png", 100, 100);
        GameApp.addSpriteSheet("knightHeavyAttack", "sprites.knight/Knight_Attack02.png", 100, 100);
        GameApp.addSpriteSheet("knightAbility1", "sprites.knight/Knight_Attack03.png", 100, 100);
        GameApp.addSpriteSheet("knightAbility2", "sprites.knight/Knight_Shield_Bash.png", 100, 100);
        GameApp.addSpriteSheet("knightDash", "sprites.knight/Knight_Dash.png", 100, 100);
        GameApp.addSpriteSheet("knightBlock", "sprites.knight/Knight_Block.png", 100, 100);
        GameApp.addSpriteSheet("knightHurt", "sprites.knight/Knight_Hurt.png", 100, 100);
        GameApp.addSpriteSheet("knightDeath", "sprites.knight/Knight_Death.png", 100, 100);

        GameApp.addSpriteSheet("greatswordSkeletonIdle",
                "sprites/greatsword-skeleton/Greatsword_Skeleton_Idle.png", 100, 100);
        GameApp.addSpriteSheet("greatswordSkeletonWalk",
                "sprites/greatsword-skeleton/Greatsword_Skeleton_Walk.png", 100, 100);
        GameApp.addSpriteSheet("greatswordSkeletonAttack1",
                "sprites/greatsword-skeleton/Greatsword_Skeleton_Attack01.png", 100, 100);
        GameApp.addSpriteSheet("greatswordSkeletonAttack2",
                "sprites/greatsword-skeleton/Greatsword_Skeleton_Attack02.png", 100, 100);
        GameApp.addSpriteSheet("greatswordSkeletonAttack3",
                "sprites/greatsword-skeleton/Greatsword_Skeleton_Attack03.png", 100, 100);
        GameApp.addSpriteSheet("greatswordSkeletonHurt",
                "sprites/greatsword-skeleton/Greatsword_Skeleton_Hurt.png", 100, 100);
        GameApp.addSpriteSheet("greatswordSkeletonDeath",
                "sprites/greatsword-skeleton/Greatsword_Skeleton_Death.png", 100, 100);

        GameApp.addFont("archerHudFont", "fonts/basic.ttf", 18, true);
        GameApp.addFont("pauseMenuFont", "fonts/basic.ttf", 24, true);
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)
                && (player1.getHealth() > 0 || player2.getHealth() > 0)) {
            pauseMenu.toggle(getWorldHeight());
        }

        pauseMenu.update(delta);
        if (!pauseMenu.isPaused() && pauseMenu.getOverlayAlpha() <= 0.01f) {
            updatePlayer(player1, delta);
            updatePlayer(player2, delta);
            greatswordSkeleton.update(delta, GROUND_Y, player1, player2);
            handleSkeletonArrowHits();
        } else {
            updateDeadPlayerAnimations(delta);
        }

        if (player1.getHealth() == 0 && player2.getHealth() == 0
                && player1.isDeathAnimationFinished() && player2.isDeathAnimationFinished()) {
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

    private void updatePlayer(Player player, float delta) {
        player.update(delta, GROUND_Y, LEVEL_WIDTH);
        player.updateArrows(delta, LEVEL_WIDTH);
    }

    private void handleSkeletonArrowHits() {
        if (greatswordSkeleton.getHealth() <= 0) {
            return;
        }
        for (Player player : new Player[]{player1, player2}) {
            int meleeDamage = player.tryMeleeHit(greatswordSkeleton.getX());
            // no hitting the skeleton from a platform high above it
            if (meleeDamage > 0 && Math.abs(player.getFeetY() - GROUND_Y) <= 65f) {
                greatswordSkeleton.takeDamage(meleeDamage,
                        greatswordSkeleton.getX() < player.getX() ? -1f : 1f);
            }
            for (Player.Arrow arrow : new ArrayList<>(player.getArrows())) {
                if (Math.abs(arrow.getX() - greatswordSkeleton.getX()) <= 55f
                        && Math.abs(arrow.getY() - greatswordSkeleton.getSpriteY(GROUND_Y)) <= 45f) {
                    greatswordSkeleton.takeDamage(arrow.isPiercing() ? 25 : 15,
                            Math.signum(arrow.getVelocityX()));
                    player.consumeArrow(arrow);
                }
            }
        }
    }

    private void updateDeadPlayerAnimations(float delta) {
        if (player1.getHealth() == 0) {
            player1.updateDeathAnimation(delta);
        }
        if (player2.getHealth() == 0) {
            player2.updateDeathAnimation(delta);
        }
    }

    // ------------------------------------------------------------------
    // Level drawing
    // ------------------------------------------------------------------

    private void drawTile(String name, float x, float y) {
        GameApp.drawTexture(name, x, y, TILE, TILE);
    }

    private void drawTile(String name, float x, float y, float size) {
        GameApp.drawTexture(name, x, y, size, size);
    }

    /** Cheap deterministic "random" number per tile, so the pattern doesn't flicker. */
    private int tileVariant(int column, int row) {
        return Math.abs(column * 31 + row * 17) % 7;
    }

    private void drawWorld() {
        float cameraLeft = getWorldCamera().position.x - getWorldWidth() / 2f;
        float cameraRight = cameraLeft + getWorldWidth();

        GameApp.clearScreen("slate-900"); // plain colour, no background for now

        int firstColumn = Math.max(0, (int) Math.floor(cameraLeft / TILE));
        int lastColumn = Math.min((int) Math.ceil(cameraRight / TILE), (int) (LEVEL_WIDTH / TILE) - 1);

        GameApp.startSpriteRendering();

        // The floor edge only uses the bottom 7 pixels of its tile,
        // so this puts its visible top exactly on GROUND_Y
        float edgeY = GROUND_Y - 7 * PIXEL;

        for (int column = firstColumn; column <= lastColumn; column++) {
            if (column * TILE >= Level.PIT_START && column * TILE < Level.PIT_END) {
                drawTile("spikeTrap", column * TILE, 0f);
                continue;
            }
            // bricks directly under the edge, down to the bottom of the screen
            for (int row = 1; edgeY - (row - 1) * TILE > 0; row++) {
                drawTile(tileVariant(column, row) < 2 ? "stoneCracked" : "stoneBrick",
                        column * TILE, edgeY - row * TILE);
            }
            drawTile("stoneFloorEdge", column * TILE, edgeY);
        }

        drawDecorations(cameraLeft, cameraRight);
        drawPlatforms();

        GameApp.endSpriteRendering();
    }

    private void drawPlatforms() {
        for (int[] p : Level.PLATFORMS) {
            // the platform art has 4 empty pixel rows at the top
            float y = p[1] * TILE - TILE + 4 * PIXEL;
            if (p[2] >= 4) { // hanging crystals under the wider ones
                for (int i = 1; i < p[2] - 1; i++) {
                    drawTile("platformCrystalUnderside", (p[0] + i) * TILE, y - TILE + 4 * PIXEL);
                }
            }
            for (int i = 0; i < p[2]; i++) {
                String name = i == 0 ? "platformLeft" : (i == p[2] - 1 ? "platformRight" : "platformMiddle");
                drawTile(name, (p[0] + i) * TILE, y);
            }
        }
    }

    private void drawDecorations(float cameraLeft, float cameraRight) {
        // things standing on the floor, by tile column
        decorate("stoneRock", 1f, 3, 8, 36, 54, 79);
        decorate("crystalBlue", 1f, 6, 28, 59, 66, 88);
        decorate("crystalPurple", 1f, 20, 38, 53, 73, 95);
        decorate("stonePillar", 2f, 12, 82, 98);   // under low platforms
        decorate("stoneArch", 2f, 85, 91, 101);    // back of the arena
    }

    private void decorate(String name, float scale, int... columns) {
        for (int column : columns) {
            drawTile(name, column * TILE, GROUND_Y, TILE * scale);
        }
    }

    // ------------------------------------------------------------------

    private void drawPlayersAndHud() {
        float cameraLeft = getWorldCamera().position.x - getWorldWidth() / 2f;
        float cameraBottom = getWorldCamera().position.y - getWorldHeight() / 2f;
        float cameraRight = cameraLeft + getWorldWidth();

        GameApp.startSpriteRendering();
        greatswordSkeleton.draw(GROUND_Y);
        drawPlayer(player1);
        drawPlayer(player2);
        GameApp.drawText("archerHudFont", "P1: A/D move  W jump  SPACE shoot  SHIFT heavy  Q piercing",
                cameraLeft + 20f, cameraBottom + getWorldHeight() - 92f, "white");
        GameApp.drawText("archerHudFont", "P2: LEFT/RIGHT move  UP jump  J shoot  K heavy  L piercing",
                cameraLeft + 20f, cameraBottom + getWorldHeight() - 118f, "white");
        GameApp.drawText("archerHudFont", "P1 H: -10 HP / X: death / R: respawn     P2 U: -10 HP / I: death / O: respawn",
                cameraLeft + 20f, cameraBottom + getWorldHeight() - 144f, "amber-200");
        GameApp.drawText("archerHudFont",
                "P1: " + player1.getAnimationLabel() + "   P2: " + player2.getAnimationLabel(),
                getWorldCamera().position.x - 180f, GROUND_Y + 18f, "white");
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
    }

    private void drawHealthBars(float cameraLeft, float cameraRight, float cameraBottom) {
        float barY = cameraBottom + getWorldHeight() - HEALTH_BAR_MARGIN - HEALTH_BAR_HEIGHT;
        float player1BarX = cameraLeft + HEALTH_BAR_MARGIN;
        float player2BarX = cameraRight - HEALTH_BAR_MARGIN - HEALTH_BAR_WIDTH;

        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(player1BarX, barY, HEALTH_BAR_WIDTH, HEALTH_BAR_HEIGHT, "slate-950");
        GameApp.drawRect(player1BarX + 2f, barY + 2f,
                (HEALTH_BAR_WIDTH - 4f) * player1.getHealth() / player1.getMaxHealth(),
                HEALTH_BAR_HEIGHT - 4f, "green-500");
        GameApp.drawRect(player2BarX, barY, HEALTH_BAR_WIDTH, HEALTH_BAR_HEIGHT, "slate-950");
        GameApp.drawRect(player2BarX + 2f, barY + 2f,
                (HEALTH_BAR_WIDTH - 4f) * player2.getHealth() / player2.getMaxHealth(),
                HEALTH_BAR_HEIGHT - 4f, "red-500");
        if (greatswordSkeleton.getHealth() > 0) {
            float skeletonBarWidth = 100f;
            float skeletonBarX = greatswordSkeleton.getX() - skeletonBarWidth / 2f;
            float skeletonBarY = GROUND_Y + 130f;
            GameApp.drawRect(skeletonBarX, skeletonBarY, skeletonBarWidth, 10f, "slate-950");
            GameApp.drawRect(skeletonBarX + 2f, skeletonBarY + 2f,
                    (skeletonBarWidth - 4f) * greatswordSkeleton.getHealth()
                            / greatswordSkeleton.getMaxHealth(),
                    6f, "red-500");
        }
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        GameApp.drawText("archerHudFont", "PLAYER 1  " + player1.getHealth() + " / " + player1.getMaxHealth(),
                player1BarX, barY - 8f, "white");
        GameApp.drawText("archerHudFont", "PLAYER 2  " + player2.getHealth() + " / " + player2.getMaxHealth(),
                player2BarX, barY - 8f, "white");
        GameApp.endSpriteRendering();
    }

    private void updateCamera() {
        float halfViewportWidth = getWorldWidth() / 2f;
        float cameraTargetX = (player1.getX() + player2.getX()) / 2f;
        float cameraX = MathUtils.clamp(cameraTargetX, halfViewportWidth, LEVEL_WIDTH - halfViewportWidth);
        getWorldCamera().position.set(cameraX, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();
    }

    private void handlePauseMenuAction(PauseMenu.Action action) {
        switch (action) {
            case NONE, RESUME -> {
            }
            case RESTART -> GameApp.switchScreen("YourGameScreen");
            case MAIN_MENU -> GameApp.switchScreen("MainMenuScreen");
            case EXIT -> Gdx.app.exit();
        }
    }

    @Override
    public void hide() {
        for (String[] tile : TILE_TEXTURES) {
            GameApp.disposeTexture(tile[0]);
        }

        GameApp.disposeSpritesheet("archerIdle");
        GameApp.disposeSpritesheet("archerWalk");
        GameApp.disposeSpritesheet("archerLightAttack");
        GameApp.disposeSpritesheet("archerHeavyAttack");
        GameApp.disposeSpritesheet("archerDash");
        GameApp.disposeSpritesheet("archerAbility1");
        GameApp.disposeSpritesheet("archerAbility2");
        GameApp.disposeSpritesheet("archerHurt");
        GameApp.disposeSpritesheet("archerDeath");

        GameApp.disposeSpritesheet("knightIdle");
        GameApp.disposeSpritesheet("knightWalk");
        GameApp.disposeSpritesheet("knightLightAttack");
        GameApp.disposeSpritesheet("knightHeavyAttack");
        GameApp.disposeSpritesheet("knightAbility1");
        GameApp.disposeSpritesheet("knightAbility2");
        GameApp.disposeSpritesheet("knightDash");
        GameApp.disposeSpritesheet("knightBlock");
        GameApp.disposeSpritesheet("knightHurt");
        GameApp.disposeSpritesheet("knightDeath");

        GameApp.disposeSpritesheet("greatswordSkeletonIdle");
        GameApp.disposeSpritesheet("greatswordSkeletonWalk");
        GameApp.disposeSpritesheet("greatswordSkeletonAttack1");
        GameApp.disposeSpritesheet("greatswordSkeletonAttack2");
        GameApp.disposeSpritesheet("greatswordSkeletonAttack3");
        GameApp.disposeSpritesheet("greatswordSkeletonHurt");
        GameApp.disposeSpritesheet("greatswordSkeletonDeath");

        GameApp.disposeTexture("piercingArrow");
        GameApp.disposeFont("archerHudFont");
        GameApp.disposeFont("pauseMenuFont");
    }
}