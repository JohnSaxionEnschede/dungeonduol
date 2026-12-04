package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class YourGameScreen extends ScalableGameScreen {
    private static final float LEVEL_WIDTH = 5000f;
    private static final float GROUND_Y = 120f;
    private static final float PLATFORM_X = 570f;
    private static final float PLATFORM_Y = 250f;
    private static final float PLATFORM_WIDTH = 270f;
    private final Player player1 = new Player(
            120f, Input.Keys.A, Input.Keys.D, Input.Keys.W,
            Input.Keys.SPACE, Input.Keys.SHIFT_LEFT, Input.Keys.Q,
            Input.Keys.H, Input.Keys.X, Input.Keys.R, true
    );
    private final Player player2 = new Player(
            660f, Input.Keys.LEFT, Input.Keys.RIGHT, Input.Keys.UP,
            Input.Keys.J, Input.Keys.K, Input.Keys.L,
            Input.Keys.U, Input.Keys.I, Input.Keys.O, false
    );
    private final PauseMenu pauseMenu = new PauseMenu();

    public YourGameScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        player1.reset(GROUND_Y);
        player2.reset(GROUND_Y);
        pauseMenu.reset(getWorldHeight(), Gdx.graphics.getHeight());
        getWorldCamera().position.set(getWorldWidth() / 2f, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();

        GameApp.addSpriteSheet("archerIdle", "sprites/archer/Archer_Idle.png", 100, 100);
        GameApp.addSpriteSheet("archerWalk", "sprites/archer/Archer_Walk.png", 100, 100);
        GameApp.addSpriteSheet("archerLightAttack", "sprites/archer/Archer_Attack01.png", 100, 100);
        GameApp.addSpriteSheet("archerHeavyAttack", "sprites/archer/Archer_Attack02.png", 100, 100);
        GameApp.addSpriteSheet("archerHurt", "sprites/archer/Archer_Hurt.png", 100, 100);
        GameApp.addSpriteSheet("archerDeath", "sprites/archer/Archer_Death.png", 100, 100);
        GameApp.addTexture("piercingArrow", "sprites/archer/Arrow02.png", com.badlogic.gdx.graphics.Texture.TextureFilter.Nearest);
        GameApp.addFont("archerHudFont", "fonts/basic.ttf", 18);
        GameApp.addFont("pauseMenuFont", "fonts/basic.ttf", 24);
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            pauseMenu.toggle(getWorldHeight());
        }

        pauseMenu.update(delta);
        boolean gameActive = !pauseMenu.isPaused() && pauseMenu.getOverlayAlpha() <= 0.01f;
        if (gameActive) {
            updatePlayer(player1, delta);
            updatePlayer(player2, delta);
        }
        updateCamera();

        float cameraLeft = getWorldCamera().position.x - getWorldWidth() / 2f;
        float cameraCenterX = getWorldCamera().position.x;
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
        GameApp.drawRect(0, 0, LEVEL_WIDTH, GROUND_Y, "amber-900");
        GameApp.drawRect(0, GROUND_Y - 16f, LEVEL_WIDTH, 16f, "slate-700");
        GameApp.drawRect(0, GROUND_Y - 22f, LEVEL_WIDTH, 6f, "slate-500");
        GameApp.drawRect(PLATFORM_X, PLATFORM_Y - 18f, PLATFORM_WIDTH, 18f, "slate-700");
        GameApp.drawRect(PLATFORM_X - 8f, PLATFORM_Y, PLATFORM_WIDTH + 16f, 18f, "slate-600");
        GameApp.drawRect(PLATFORM_X - 8f, PLATFORM_Y + 14f, PLATFORM_WIDTH + 16f, 6f, "slate-500");
        GameApp.drawRect(PLATFORM_X + 34f, PLATFORM_Y - 48f, 14f, 30f, "slate-700");
        GameApp.drawRect(PLATFORM_X + PLATFORM_WIDTH - 48f, PLATFORM_Y - 48f, 14f, 30f, "slate-700");
        float firstVisibleTorchX = Math.max(240f, (float) Math.floor((cameraLeft - 240f) / 480f) * 480f + 240f);
        for (float torchX = firstVisibleTorchX; torchX < cameraLeft + getWorldWidth() + 240f && torchX < LEVEL_WIDTH; torchX += 480f) {
            GameApp.drawRect(torchX, GROUND_Y + 320f, 12f, 48f, "amber-800");
            GameApp.drawRect(torchX - 7f, GROUND_Y + 360f, 26f, 26f, "orange-500");
            GameApp.drawRect(torchX - 2f, GROUND_Y + 365f, 16f, 16f, "amber-200");
        }
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        drawPlayer(player1);
        drawPlayer(player2);
        GameApp.drawText("archerHudFont", "P1  A/D move  W jump  SPACE shoot  SHIFT heavy  Q piercing", cameraLeft + 20f, cameraBottom + getWorldHeight() - 28f, "white");
        GameApp.drawText("archerHudFont", "P2  LEFT/RIGHT move  UP jump  J shoot  K heavy  L piercing", cameraLeft + 20f, cameraBottom + getWorldHeight() - 56f, "white");
        GameApp.drawText("archerHudFont", "P1 H hurt / X death / R respawn     P2 U hurt / I death / O respawn", cameraLeft + 20f, cameraBottom + getWorldHeight() - 84f, "amber-200");
        GameApp.drawText("archerHudFont", "P1: " + player1.getAnimationLabel() + "   P2: " + player2.getAnimationLabel(), cameraLeft + 20f, GROUND_Y + 18f, "white");
        GameApp.drawText("archerHudFont", "WORLD", cameraCenterX - 30f, cameraBottom + 18f, "white");
        GameApp.endSpriteRendering();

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
        player.update(delta, GROUND_Y, PLATFORM_X, PLATFORM_Y, PLATFORM_WIDTH, LEVEL_WIDTH);
        player.updateArrows(delta, LEVEL_WIDTH);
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
                    arrow.getVelocityX() < 0 ? 180f : 0f,
                    false,
                    false
            );
        }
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
        GameApp.disposeSpritesheet("archerIdle");
        GameApp.disposeSpritesheet("archerWalk");
        GameApp.disposeSpritesheet("archerLightAttack");
        GameApp.disposeSpritesheet("archerHeavyAttack");
        GameApp.disposeSpritesheet("archerHurt");
        GameApp.disposeSpritesheet("archerDeath");
        GameApp.disposeTexture("piercingArrow");
        GameApp.disposeFont("archerHudFont");
        GameApp.disposeFont("pauseMenuFont");
    }
}
