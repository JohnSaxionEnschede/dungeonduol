package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

import java.util.ArrayList;

public class YourGameScreen extends ScalableGameScreen {
    private static final float LEVEL_WIDTH = 5000f;
    private static final float GROUND_Y = 120f;
    private static final float PLATFORM_X = 570f;
    private static final float PLATFORM_Y = 250f;
    private static final float PLATFORM_WIDTH = 270f;
    private static final float HEALTH_BAR_WIDTH = 300f;
    private static final float HEALTH_BAR_HEIGHT = 24f;
    private static final float HEALTH_BAR_MARGIN = 35f;

    private final Player player1 = new Player(
            new CharacterStats("knight"), 120f, Input.Keys.A, Input.Keys.D, Input.Keys.W,
            Input.Keys.Q, Input.Keys.SHIFT_LEFT, Input.Keys.S,
            Input.Keys.SPACE, Input.Keys.B, Input.Keys.C, Input.Keys.V,
            Input.Keys.H, Input.Keys.X, Input.Keys.R,  true
    );
    private final Player player2 = new Player(
            new CharacterStats("archer"), 660f, Input.Keys.LEFT, Input.Keys.RIGHT, Input.Keys.UP,
            Input.Keys.NUMPAD_DOT, Input.Keys.NUMPAD_ENTER, Input.Keys.DOWN,
            Input.Keys.NUMPAD_1, Input.Keys.NUMPAD_2, Input.Keys.NUMPAD_3, Input.Keys.NUMPAD_6,
            Input.Keys.U, Input.Keys.I, Input.Keys.O, false
    );
    private final PauseMenu pauseMenu = new PauseMenu();
    private final GreatswordSkeleton[] greatswordSkeletons = {
            new GreatswordSkeleton(900f),
            new GreatswordSkeleton(1800f),
            new GreatswordSkeleton(3000f)
    };
    private static final float SHIELD_BASH_STUN_TIME = 1.0f;   // hoe lang een skeleton gestund is
    private static final float BARRAGE_FRAME_TIME = 0.07f;   // 14 plaatjes ≈ 1 sec
    private static final int BARRAGE_DAMAGE = 30;
    private static final float BARRAGE_RADIUS = 120f;   // hoe breed de pijlenregen is
    private float barrageTime = -1f;                          // -1 = geen barrage bezig
    private float barrageX;
    private boolean barrageHit;
    private GreatswordSkeleton barrageTarget;

    public YourGameScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        player1.reset(GROUND_Y);
        player2.reset(GROUND_Y);
        for (GreatswordSkeleton skeleton : greatswordSkeletons) {
            skeleton.reset();
        }
        pauseMenu.reset(getWorldHeight());
        getWorldCamera().position.set(getWorldWidth() / 2f, getWorldHeight() / 2f, 0f);
        getWorldCamera().update();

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
        GameApp.addSpriteSheet("archerBarrage", "sprites/archer/Archer_Barrage.png", 100, 100);
        GameApp.addTexture("piercingArrow", "sprites/archer/Arrow02.png",
                com.badlogic.gdx.graphics.Texture.TextureFilter.Nearest);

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

        // healing & stars
        GameApp.addSpriteSheet("healPotion", "sprites.effects/Healing_Potion.png", 100, 100);
        GameApp.addSpriteSheet("healGlow", "sprites.effects/Priest_Heal_effect.png", 100, 100);
        GameApp.addSpriteSheet("stunStars", "sprites.effects/Stun_Stars.png", 100, 100);

        GreatswordSkeleton.loadAssets();

        GameApp.addFont("archerHudFont", "fonts/basic.ttf", 18, true);
        GameApp.addFont("pauseMenuFont", "fonts/basic.ttf", 32, true);
        GameApp.addFont("pauseTitleFont", "fonts/basic.ttf", 64, true);
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)
                && (player1.getHealth() > 0 || player2.getHealth() > 0)) {
            pauseMenu.toggle(getWorldHeight());
        }
        if (GameApp.isKeyJustPressed(Input.Keys.F)){
            GameApp.switchScreen("Level1");
            return;
        }

        pauseMenu.update(delta);
        if (!pauseMenu.isPaused() && pauseMenu.getOverlayAlpha() <= 0.01f) {
            updatePlayer(player1, delta);
            updatePlayer(player2, delta);
            if (player1.consumeHealRequest()) {
                player2.receiveHeal(Player.HEAL_AMOUNT);
            }
            if (player2.consumeHealRequest()) {
                player1.receiveHeal(Player.HEAL_AMOUNT);
            }
            for (GreatswordSkeleton skeleton : greatswordSkeletons) {
                skeleton.update(delta, GROUND_Y, player1, player2);
            }
            if (player1.consumeBarrageRequest()) {
                startBarrage(player1);
            }
            if (player2.consumeBarrageRequest()) {
                startBarrage(player2);
            }
            updateBarrage(delta);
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
        player.update(delta, GROUND_Y, PLATFORM_X, PLATFORM_Y, PLATFORM_WIDTH, LEVEL_WIDTH);
        player.updateArrows(delta, LEVEL_WIDTH);
    }

    private void handleSkeletonArrowHits() {
        for (Player player : new Player[]{player1, player2}) {
            for (GreatswordSkeleton skeleton : greatswordSkeletons) {
                if (skeleton.getHealth() <= 0) {
                    continue;
                }
                int meleeDamage = player.tryMeleeHit(skeleton, skeleton.getX());
                if (meleeDamage > 0) {
                    skeleton.takeDamage(meleeDamage,
                            skeleton.getX() < player.getX() ? -1f : 1f);
                    if (player.isShieldBashing()) {
                        skeleton.stun(SHIELD_BASH_STUN_TIME);
                    }
                }
                for (Player.Arrow arrow : new ArrayList<>(player.getArrows())) {
                    if (!arrow.hasHit(skeleton)
                            && Math.abs(arrow.getX() - skeleton.getX()) <= 55f
                            && Math.abs(arrow.getY() - skeleton.getSpriteY(GROUND_Y)) <= 45f) {
                        skeleton.takeDamage(arrow.isPiercing() ? 25 : 15,
                                Math.signum(arrow.getVelocityX()));
                        if (arrow.registerHit(skeleton)) {
                            player.consumeArrow(arrow);
                            break;
                        }
                    }
                }
            }
        }
    }

    private GreatswordSkeleton findNearestSkeleton(float fromX) {
        GreatswordSkeleton nearest = null;
        for (GreatswordSkeleton skeleton : greatswordSkeletons) {
            if (skeleton.getHealth() > 0
                    && (nearest == null
                    || Math.abs(skeleton.getX() - fromX) < Math.abs(nearest.getX() - fromX))) {
                nearest = skeleton;
            }
        }
        return nearest;
    }

    private void startBarrage(Player caster) {
        GreatswordSkeleton target = findNearestSkeleton(caster.getX());
        if (target == null) {
            return;              // geen levende skeleton: niets doen
        }
        barrageTarget = target;
        barrageX = target.getX();
        barrageTime = 0f;
        barrageHit = false;
    }

    private void updateBarrage(float delta) {
        if (barrageTime < 0f) {
            return;
        }
        barrageTime += delta;
        // plaatje 4: de pijlen raken de grond
        if (!barrageHit && barrageTime >= 4 * BARRAGE_FRAME_TIME) {
            barrageHit = true;
            for (GreatswordSkeleton skeleton : greatswordSkeletons) {
                if (skeleton.getHealth() > 0
                        && Math.abs(skeleton.getX() - barrageX) <= BARRAGE_RADIUS) {
                    skeleton.takeDamage(BARRAGE_DAMAGE);
                }
            }
        }
        if (barrageTime >= 14 * BARRAGE_FRAME_TIME) {
            barrageTime = -1f;   // klaar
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
        for (GreatswordSkeleton skeleton : greatswordSkeletons) {
            skeleton.draw(GROUND_Y);
        }
        // aparte barage
        if (barrageTime >= 0f) {
            int frame = Math.min((int) (barrageTime / BARRAGE_FRAME_TIME), 13);
            GameApp.drawSpritesheetFrameCentered("archerBarrage", 0, frame,
                    barrageX, barrageTarget.getSpriteY(GROUND_Y) + 10f,
                    Player.SPRITE_SIZE, Player.SPRITE_SIZE, 0f, false, false);
        }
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
        for (GreatswordSkeleton skeleton : greatswordSkeletons) {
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
        GameApp.disposeSpritesheet("archerIdle");
        GameApp.disposeSpritesheet("archerWalk");
        GameApp.disposeSpritesheet("archerLightAttack");
        GameApp.disposeSpritesheet("archerHeavyAttack");GameApp.disposeSpritesheet("archerDash");
        GameApp.disposeSpritesheet("archerAbility1");
        GameApp.disposeSpritesheet("archerAbility2");
        GameApp.disposeSpritesheet("archerBarrage");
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

        GameApp.disposeSpritesheet("healPotion");
        GameApp.disposeSpritesheet("healGlow");
        GameApp.disposeSpritesheet("stunStars");

        GreatswordSkeleton.disposeAssets();

        GameApp.disposeTexture("piercingArrow");
        GameApp.disposeFont("archerHudFont");
        GameApp.disposeFont("pauseMenuFont");
        GameApp.disposeFont("pauseTitleFont");
    }
}
