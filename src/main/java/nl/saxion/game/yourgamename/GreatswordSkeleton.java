package nl.saxion.game.yourgamename;

import nl.saxion.gameapp.GameApp;

public final class GreatswordSkeleton {
    private static final float SPRITE_SIZE = 200f;
    private static final float MOVE_SPEED = 90f;
    private static final float ATTACK_VERTICAL_RANGE = 65f;
    private static final float ATTACK_COOLDOWN = 1.4f;
    private static final float KNOCKBACK_FORCE = 300f;
    private static final float KNOCKBACK_DURATION = 0.25f;
    private static final float DEATH_KNOCKBACK_FORCE = 180f;
    private static final float DEATH_KNOCKBACK_DURATION = 0.2f;
    private static final int MAX_HEALTH = 100;
    private static final int ATTACK_DAMAGE = 15;
    private static final float STUN_STARS_FRAME_TIME = 0.07f;

    private enum Animation {
        IDLE("greatswordSkeletonIdle", 6, 0.13f, true, -1),
        WALK("greatswordSkeletonWalk", 9, 0.09f, true, -1),
        ATTACK_1("greatswordSkeletonAttack1", 9, 0.1f, false, 5, 120f),
        ATTACK_2("greatswordSkeletonAttack2", 12, 0.1f, false, 7, 220f),
        ATTACK_3("greatswordSkeletonAttack3", 8, 0.1f, false, 5, 100f),
        HURT("greatswordSkeletonHurt", 4, 0.12f, false, -1),
        DEATH("greatswordSkeletonDeath", 4, 0.18f, false, -1);

        final String spritesheet;
        final int frameCount;
        final float frameDuration;
        final boolean loops;
        final int hitFrame;
        final float attackRange;

        Animation(String spritesheet, int frameCount, float frameDuration, boolean loops, int hitFrame) {
            this(spritesheet, frameCount, frameDuration, loops, hitFrame, 0f);
        }

        Animation(String spritesheet, int frameCount, float frameDuration, boolean loops,
                  int hitFrame, float attackRange) {
            this.spritesheet = spritesheet;
            this.frameCount = frameCount;
            this.frameDuration = frameDuration;
            this.loops = loops;
            this.hitFrame = hitFrame;
            this.attackRange = attackRange;
        }

        float duration() {
            return frameCount * frameDuration;
        }
    }

    private final int maxHealth = MAX_HEALTH;
    private float spawnX;
    private float x;
    private float animationTime;
    private float attackCooldown;
    private float knockbackVelocityX;
    private float knockbackTimeLeft;
    private float knockbackDuration;
    private float stunTimeLeft;
    private float stunDuration;
    private int health = MAX_HEALTH;
    private int frame;
    private int nextAttack;
    private boolean facingLeft = true;
    private boolean attackHit;
    private Animation animation = Animation.IDLE;

    public GreatswordSkeleton(float x) {
        spawnX = x;
        reset();
    }

    public static void loadAssets() {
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
    }

    public static void disposeAssets() {
        GameApp.disposeSpritesheet("greatswordSkeletonIdle");
        GameApp.disposeSpritesheet("greatswordSkeletonWalk");
        GameApp.disposeSpritesheet("greatswordSkeletonAttack1");
        GameApp.disposeSpritesheet("greatswordSkeletonAttack2");
        GameApp.disposeSpritesheet("greatswordSkeletonAttack3");
        GameApp.disposeSpritesheet("greatswordSkeletonHurt");
        GameApp.disposeSpritesheet("greatswordSkeletonDeath");
    }

    public void reset() {
        x = spawnX;
        health = MAX_HEALTH;
        attackCooldown = 0f;
        knockbackVelocityX = 0f;
        knockbackTimeLeft = 0f;
        knockbackDuration = 0f;
        stunTimeLeft = 0f;
        stunDuration = 0f;
        nextAttack = 0;
        facingLeft = true;
        animation = Animation.IDLE;
        animationTime = 0f;
        frame = 0;
        attackHit = false;
    }

    public void reset(float spawnX) {
        this.spawnX = spawnX;
        reset();
    }

    public void update(float delta, float groundY, Player... players) {
        if (health <= 0) {
            updateKnockback(delta);
            updateAnimation(delta);
            return;
        }

        updateKnockback(delta);

        attackCooldown = Math.max(0f, attackCooldown - delta);
        // gestund (shield bash): niet lopen en niet aanvallen
        if (stunTimeLeft > 0f) {
            stunTimeLeft = Math.max(0f, stunTimeLeft - delta);
            if (animation != Animation.HURT) {
                setAnimation(Animation.IDLE);
            }
            updateAnimation(delta);
            return;
        }
        if (animation == Animation.HURT) {
            updateAnimation(delta);
            return;
        }

        Player target = findNearestPlayer(players, groundY);
        if (target == null) {
            setAnimation(Animation.IDLE);
            updateAnimation(delta);
            return;
        }

        float distance = target.getX() - x;
        facingLeft = distance < 0f;
        if (isAttacking()) {
            updateAttack(delta, target, groundY);
            return;
        }

        Animation nextAttack = getNextAttack();
        if (Math.abs(distance) <= nextAttack.attackRange && attackCooldown <= 0f) {
            startNextAttack();
        } else if (Math.abs(distance) > nextAttack.attackRange * 0.75f) {
            x += Math.signum(distance) * MOVE_SPEED * delta;
            setAnimation(Animation.WALK);
        } else if (!isAttacking()) {
            setAnimation(Animation.IDLE);
        }

        if (isAttacking()) {
            updateAttack(delta, target, groundY);
        } else {
            updateAnimation(delta);
        }
    }

    private void updateKnockback(float delta) {
        if (knockbackTimeLeft > 0f) {
            float knockbackFade = knockbackTimeLeft / knockbackDuration;
            x += knockbackVelocityX * knockbackFade * delta;
            knockbackTimeLeft = Math.max(0f, knockbackTimeLeft - delta);
        }
    }

    private Player findNearestPlayer(Player[] players, float groundY) {
        Player nearest = null;
        float nearestDistance = Float.MAX_VALUE;
        for (Player player : players) {
            if (player.getHealth() <= 0
                    || Math.abs(player.getFeetY() - groundY) > ATTACK_VERTICAL_RANGE) {
                continue;
            }
            float distance = Math.abs(player.getX() - x);
            if (distance < nearestDistance) {
                nearest = player;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private void startNextAttack() {
        setAnimation(getNextAttack());
        nextAttack = (nextAttack + 1) % 3;
        attackCooldown = ATTACK_COOLDOWN;
    }

    private Animation getNextAttack() {
        switch (nextAttack) {
            case 0:
                return Animation.ATTACK_1;
            case 1:
                return Animation.ATTACK_2;
            default:
                return Animation.ATTACK_3;
        }
    }

    private void updateAttack(float delta, Player target, float groundY) {
        float previousTime = animationTime;
        animationTime += delta;
        frame = Math.min((int) (animationTime / animation.frameDuration), animation.frameCount - 1);
        float hitTime = animation.hitFrame * animation.frameDuration;
        if (!attackHit && previousTime < hitTime && animationTime >= hitTime) {
            attackHit = true;
            if (target.getHealth() > 0
                    && Math.abs(target.getFeetY() - groundY) <= ATTACK_VERTICAL_RANGE
                    && Math.abs(target.getX() - x) <= animation.attackRange) {
                boolean wasBlocking = target.isBlocking();
                float direction = target.getX() < x ? -1f : 1f;
                target.takeDamage(ATTACK_DAMAGE, attackTypeFor(animation), direction);
                if (target.getHealth() > 0 && !wasBlocking) {
                    target.applyKnockback(direction, 420f, 0.35f);
                }
            }
        }
        if (animationTime >= animation.duration()) {
            setAnimation(Animation.IDLE);
        }
    }

    private Player.AttackType attackTypeFor (Animation attack) {
        if (attack == Animation.ATTACK_2) {
            return Player.AttackType.HEAVY;
        } else if (attack == Animation.ATTACK_3) {
            return Player.AttackType.ABILITY;
        }
        return Player.AttackType.NORMAL;

    }

    private void updateAnimation(float delta) {
        animationTime += delta;
        if (animation.loops) {
            frame = (int) (animationTime / animation.frameDuration) % animation.frameCount;
        } else {
            frame = Math.min((int) (animationTime / animation.frameDuration), animation.frameCount - 1);
            if (animationTime >= animation.duration()) {
                setAnimation(health <= 0 ? Animation.DEATH : Animation.IDLE);
            }
        }
    }

    private boolean isAttacking() {
        return animation == Animation.ATTACK_1
                || animation == Animation.ATTACK_2
                || animation == Animation.ATTACK_3;
    }

    private void setAnimation(Animation next) {
        if (animation != next) {
            animation = next;
            animationTime = 0f;
            frame = 0;
            attackHit = false;
        }
    }

    public void takeDamage(int damage) {
        takeDamage(damage, 0f);
    }

    public void takeDamage(int damage, float knockbackDirection) {
        if (damage <= 0 || health <= 0) {
            return;
        }
        health = Math.max(0, health - damage);
        setAnimation(health == 0 ? Animation.DEATH : Animation.HURT);
        if (health == 0) {
            float direction = knockbackDirection == 0f
                    ? (facingLeft ? 1f : -1f)
                    : knockbackDirection;
            knockbackVelocityX = Math.signum(direction) * DEATH_KNOCKBACK_FORCE;
            knockbackTimeLeft = DEATH_KNOCKBACK_DURATION;
            knockbackDuration = DEATH_KNOCKBACK_DURATION;
        } else {
            applyKnockback(knockbackDirection, KNOCKBACK_FORCE, KNOCKBACK_DURATION);
        }
    }

    public void applyKnockback(float direction, float force, float duration) {
        if (health <= 0 || direction == 0f || force <= 0f || duration <= 0f) {
            return;
        }
        knockbackVelocityX = Math.signum(direction) * force;
        knockbackTimeLeft = duration;
        knockbackDuration = duration;
    }

    public void stun(float duration) {
        if (health <= 0 || duration <= 0f) {
            return;
        }
        stunTimeLeft = duration;
        stunDuration = duration;
    }

    public boolean isStunned() {
        return health > 0 && stunTimeLeft > 0f;
    }

    public void draw(float groundY) {
        GameApp.drawSpritesheetFrameCentered(
                animation.spritesheet,
                0,
                frame,
                x,
                groundY + SPRITE_SIZE * 0.07f,
                SPRITE_SIZE,
                SPRITE_SIZE,
                0f,
                facingLeft,
                false
        );
        if (isStunned()) {
            float timeStunned = stunDuration - stunTimeLeft;
            int starsFrame = (int) (timeStunned / STUN_STARS_FRAME_TIME) % 8;   // 8 plaatjes, blijft rondgaan
            GameApp.drawSpritesheetFrameCentered("stunStars", 0, starsFrame,
                    x, getSpriteY(groundY) + 50f,
                    SPRITE_SIZE, SPRITE_SIZE, 0f, false, false);
        }
    }

    public float getX() {
        return x;
    }

    public float getSpriteY(float groundY) {
        return groundY + SPRITE_SIZE * 0.07f;
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    // ---------------- Multiplayer: de host stuurt de skeletons naar de andere speler ----------------

    public void writeNetworkState(StringBuilder sb) {
        sb.append(x).append(' ').append(health).append(' ').append(animation.ordinal()).append(' ')
                .append(animationTime).append(' ').append(facingLeft ? 1 : 0).append(' ')
                .append(stunTimeLeft).append(' ').append(stunDuration);
    }

    /** Leest 7 waarden vanaf parts[i]; geeft de index erna terug. */
    public int applyNetworkState(String[] parts, int i) {
        x = Float.parseFloat(parts[i++]);
        health = Integer.parseInt(parts[i++]);
        animation = Animation.values()[Integer.parseInt(parts[i++])];
        animationTime = Float.parseFloat(parts[i++]);
        facingLeft = parts[i++].equals("1");
        stunTimeLeft = Float.parseFloat(parts[i++]);
        stunDuration = Float.parseFloat(parts[i++]);
        if (animation.loops) {
            frame = (int) (animationTime / animation.frameDuration) % animation.frameCount;
        } else {
            frame = Math.min((int) (animationTime / animation.frameDuration), animation.frameCount - 1);
        }
        return i;
    }
}
