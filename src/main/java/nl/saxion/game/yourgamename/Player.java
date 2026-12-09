package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Player {
    //Arrow flight
    public static final class Arrow {
        private float x;
        private final float y;
        private final float velocityX;
        private final boolean piercing;

        private Arrow(float x, float y, float velocityX, boolean piercing) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.piercing = piercing;
        }

        public float getX() {
            return x;
        }

        public float getY() {
            return y;
        }

        public float getVelocityX() {
            return velocityX;
        }

        public boolean isPiercing() {
            return piercing;
        }
    }

    // Jumping, Arrow speed and Gravity
    private static final float SPEED = 260f;
    private static final float ARROW_SPEED = 620f;
    public static final float SPRITE_SIZE = 200f;
    private static final int MAX_HEALTH = 100;
    private static final float GRAVITY = 1500f;
    private static final float JUMP_SPEED = 700f;
    private static final float SPRITE_FOOT_OFFSET = SPRITE_SIZE * 0.43f;
    private static final float ARROW_HAND_OFFSET_X = SPRITE_SIZE * 0.4f;

    //Cooldown
    String characterType;
    boolean canBlock;
    Cooldown dashCd;
    Cooldown abilityFlameSwordCd;
    Cooldown abilityShieldBashCd;
    Cooldown abilityPiercingShotCd;
    Cooldown abilityArrowRainCd;


    private final int leftKey;
    private final int rightKey;
    private final int jumpKey;
    //private final int healingKey;
    //private final int dashKey
    private final int lightAttackKey;
    private final int heavyAttackKey;
    private final int piercingAttackKey;
    private final int hurtKey;
    private final int deathKey;
    private final int respawnKey;
    private final float spawnX;
    private final boolean mouseAttacks;
    private final List<Arrow> arrows = new ArrayList<>();
    private final ArcherAnimator animator = new ArcherAnimator();

    private float x;
    private float y;
    private float verticalVelocity;
    private float nextArrowSpeed = ARROW_SPEED;
    private boolean nextArrowPiercing;
    private boolean facingLeft;
    private int health = MAX_HEALTH;

    public Player(String characterType) {
        this.characterType = characterType;

        if (characterType.equals("knight")) {
            canBlock = true;
            dashCd = new Cooldown(2f);
            abilityFlameSwordCd = new Cooldown(5f);
            abilityShieldBashCd = new Cooldown(5f);
        } else if (characterType.equals("archer")) {
            canBlock = false;
            dashCd = new Cooldown(0.8f);
            abilityPiercingShotCd = new Cooldown(4f);
            abilityArrowRainCd = new Cooldown(4f);
        } else {
            throw new IllegalArgumentException("Unknown character type: " + characterType);
        }

        leftKey = Input.Keys.A;
        rightKey = Input.Keys.D;
        jumpKey = Input.Keys.W;
       // healingKey = Input.Keys.S;
        lightAttackKey = Input.Keys.SPACE;
        heavyAttackKey = Input.Keys.SHIFT_LEFT;
        piercingAttackKey = Input.Keys.Q;
        hurtKey = Input.Keys.H;
        deathKey = Input.Keys.X;
        respawnKey = Input.Keys.R;
        spawnX = 120f;
        mouseAttacks = true;
    }

    public Player(float spawnX, int leftKey, int rightKey, int jumpKey,
                  int lightAttackKey, int heavyAttackKey, int piercingAttackKey,
                  int hurtKey, int deathKey, int respawnKey, boolean mouseAttacks) {
        this.characterType = "archer";
        this.canBlock = false;
        this.dashCd = new Cooldown(0.8f);
        this.abilityPiercingShotCd = new Cooldown(4f);
        this.abilityArrowRainCd = new Cooldown(4f);
        this.spawnX = spawnX;
        this.leftKey = leftKey;
        this.rightKey = rightKey;
        this.jumpKey = jumpKey;
        this.lightAttackKey = lightAttackKey;
        this.heavyAttackKey = heavyAttackKey;
        this.piercingAttackKey = piercingAttackKey;
        this.hurtKey = hurtKey;
        this.deathKey = deathKey;
        this.respawnKey = respawnKey;
        this.mouseAttacks = mouseAttacks;
    }

    public void reset(float groundY) {
        x = spawnX;
        y = groundY + SPRITE_SIZE / 2f;
        verticalVelocity = 0f;
        nextArrowSpeed = ARROW_SPEED;
        nextArrowPiercing = false;
        facingLeft = false;
        health = MAX_HEALTH;
        arrows.clear();
        if (abilityPiercingShotCd != null) {
            abilityPiercingShotCd.reset();
        }
        animator.setState(ArcherAnimator.State.IDLE);
    }

    public void takeDamage(int damage) {
        if (damage <= 0 || health <= 0) {
            return;
        }
        health = Math.max(0, health - damage);
        animator.setState(health == 0 ? ArcherAnimator.State.DEATH : ArcherAnimator.State.HURT);
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return MAX_HEALTH;
    }

    public void update(float delta, float groundY, float platformX, float platformY,
                       float platformWidth, float levelWidth) {
        if (abilityPiercingShotCd != null) {
            abilityPiercingShotCd.update(delta);
        }

        if (animator.isState(ArcherAnimator.State.DEATH)) {
            if (health > 0 && GameApp.isKeyJustPressed(respawnKey)) {
                reset(groundY);
            } else {
                releaseArrowIfReady(animator.update(delta));
            }
            return;
        }

        if (GameApp.isKeyJustPressed(deathKey)) {
            animator.setState(ArcherAnimator.State.DEATH);
            return;
        }

        boolean canStartAttack = animator.isState(ArcherAnimator.State.IDLE)
                || animator.isState(ArcherAnimator.State.WALKING);
        if (GameApp.isKeyJustPressed(hurtKey)) {
            takeDamage(10);
        } else if (canStartAttack && GameApp.isKeyJustPressed(piercingAttackKey)
                && abilityPiercingShotCd != null && abilityPiercingShotCd.isReady()) {
            animator.setState(ArcherAnimator.State.ABILITY_1);
            nextArrowSpeed = ARROW_SPEED * 1.5f;
            nextArrowPiercing = true;
            abilityPiercingShotCd.start();
        } else if (canStartAttack && GameApp.isKeyJustPressed(heavyAttackKey)) {
            animator.setState(ArcherAnimator.State.HEAVY_ATTACK);
            nextArrowSpeed = ARROW_SPEED * 1.25f;
            nextArrowPiercing = false;
        } else if (canStartAttack && (GameApp.isKeyJustPressed(lightAttackKey)
                || (mouseAttacks && GameApp.isButtonJustPressed(Input.Buttons.LEFT)))) {
            animator.setState(ArcherAnimator.State.LIGHT_ATTACK);
            nextArrowSpeed = ARROW_SPEED;
            nextArrowPiercing = false;
        }

        float moveX = 0f;
        if (GameApp.isKeyPressed(leftKey)) {
            moveX -= 1f;
        }
        if (GameApp.isKeyPressed(rightKey)) {
            moveX += 1f;
        }

        float feetY = y - SPRITE_SIZE / 2f;
        boolean grounded = feetY <= groundY || isStandingOnPlatform(feetY, platformX, platformY, platformWidth);
        if (grounded && GameApp.isKeyJustPressed(jumpKey)) {
            verticalVelocity = JUMP_SPEED;
        }

        if (moveX != 0f) {
            x += moveX * SPEED * delta;
            facingLeft = moveX < 0f;
        }

        float previousFeetY = feetY;
        verticalVelocity -= GRAVITY * delta;
        y += verticalVelocity * delta;
        feetY = y - SPRITE_SIZE / 2f;
        if (verticalVelocity <= 0f && previousFeetY >= platformY
                && feetY <= platformY && overlapsPlatformHorizontally(platformX, platformWidth)) {
            y = platformY + SPRITE_SIZE / 2f;
            verticalVelocity = 0f;
        } else if (feetY <= groundY) {
            y = groundY + SPRITE_SIZE / 2f;
            verticalVelocity = 0f;
        }
        x = MathUtils.clamp(x, SPRITE_SIZE / 2f, levelWidth - SPRITE_SIZE / 2f);

        if (animator.isState(ArcherAnimator.State.IDLE)
                || animator.isState(ArcherAnimator.State.WALKING)) {
            animator.setState(moveX != 0f ? ArcherAnimator.State.WALKING : ArcherAnimator.State.IDLE);
        }
        releaseArrowIfReady(animator.update(delta));
    }

    public void updateArrows(float delta, float levelWidth) {
        Iterator<Arrow> iterator = arrows.iterator();
        while (iterator.hasNext()) {
            Arrow arrow = iterator.next();
            arrow.x += arrow.velocityX * delta;
            if (arrow.x < -40f || arrow.x > levelWidth + 40f) {
                iterator.remove();
            }
        }
    }

    public void updateDeathAnimation(float delta) {
        if (animator.isState(ArcherAnimator.State.DEATH)) {
            animator.update(delta);
        }
    }

    public boolean isDeathAnimationFinished() {
        return animator.isState(ArcherAnimator.State.DEATH) && animator.isFinished();
    }

    private void releaseArrowIfReady(boolean shouldReleaseArrow) {
        if (shouldReleaseArrow) {
            float direction = facingLeft ? -1f : 1f;
            arrows.add(new Arrow(
                    x + direction * ARROW_HAND_OFFSET_X,
                    y - SPRITE_FOOT_OFFSET,
                    direction * nextArrowSpeed,
                    nextArrowPiercing
            ));
        }
    }

    private boolean isStandingOnPlatform(float feetY, float platformX, float platformY, float platformWidth) {
        return Math.abs(feetY - platformY) < 1f && overlapsPlatformHorizontally(platformX, platformWidth);
    }

    private boolean overlapsPlatformHorizontally(float platformX, float platformWidth) {
        float playerLeft = x - SPRITE_SIZE * 0.25f;
        float playerRight = x + SPRITE_SIZE * 0.25f;
        return playerRight > platformX && playerLeft < platformX + platformWidth;
    }

    public float getX() {
        return x;
    }

    public float getSpriteY() {
        return y - SPRITE_FOOT_OFFSET;
    }

    public boolean isFacingLeft() {
        return facingLeft;
    }

    public String getAnimationSpritesheet() {
        return animator.getSpritesheet();
    }

    public int getAnimationFrame() {
        return animator.getFrame();
    }

    public String getAnimationLabel() {
        return animator.getLabel();
    }

    public List<Arrow> getArrows() {
        return arrows;
    }
}
