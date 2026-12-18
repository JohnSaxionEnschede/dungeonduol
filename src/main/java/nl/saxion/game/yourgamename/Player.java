package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class Player {
    //Arrow flight
    public static final class Arrow {
        private float x;
        private final float y;
        private final float velocityX;
        private final boolean piercing;
        private int hitsLeft;
        private final List<Object> alreadyHit = new ArrayList<>();

        private Arrow(float x, float y, float velocityX, boolean piercing) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.piercing = piercing;
            this.hitsLeft = piercing ? 2 : 1;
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

        public boolean hasHit(Object target) {
            return alreadyHit.contains(target);
        }

        // geeft true terug als de pijl op is en weg moet
        public boolean registerHit(Object target) {
            alreadyHit.add(target);
            hitsLeft--;
            return hitsLeft <= 0;
        }
    }

    public enum AttackType { NORMAL, HEAVY, ABILITY }

    /**
     * Multiplayer: een speler die op de andere computer bestuurd wordt.
     * Schade, knockback en healing voor die speler gaan via het netwerk naar zijn eigenaar.
     */
    public interface RemoteControl {
        void sendDamage(int damage, AttackType type, float direction);

        void sendKnockback(float direction, float force, float stunTime);

        void sendHeal(int amount);
    }

    private RemoteControl remote;      // null = deze computer bestuurt de speler
    private float networkX;
    private float networkY;
    private boolean hasNetworkState;

    // Jumping, Running, Dashing and Arrow speed + Gravity
    private static final float DASH_SPEED = 900f;
    private static final float DASH_DURATION = 0.15f;
    private static final float BASH_SPEED = 500f;
    private static final float BASH_DURATION = 0.2f;
    private static final float SPEED = 260f;
    private static final float ARROW_SPEED = 620f;
    public static final float SPRITE_SIZE = 200f;
    private static final int MAX_HEALTH = 100;
    private static final float GRAVITY = 1500f;
    private static final float JUMP_SPEED = 650f;
    private static final float SPRITE_FOOT_OFFSET = SPRITE_SIZE * 0.43f;
    private static final float FOOT_HALF_WIDTH = 18f;   // halve breedte van de voeten (het poppetje zelf is ~40px)
    private static final float STEP_HEIGHT = 14f;       // zo hoog kun je zonder springen opstappen
    private static final float ARROW_HAND_OFFSET_X = SPRITE_SIZE * 0.4f;
    private static final float MAX_BLOCK_TIME = 3f;
    /** Zo kort voor de klap blocken of dashen telt als perfect. */
    private static final float PERFECT_WINDOW = 0.28f;
    public static final int HEAL_AMOUNT = 25;
    private static final float HEAL_EFFECT_TIME = 0.88f;

    // Cooldown
    String characterType;
    boolean canBlock;
    Cooldown blockCd;
    Cooldown lightAttackCd;
    Cooldown heavyAttackCd;
    Cooldown dashCd;
    Cooldown ability1Cd;
    Cooldown ability2Cd;

    // Lijsten
    private final List<Cooldown> cooldownLijst = new ArrayList<>();
    private final List<Arrow> arrows = new ArrayList<>();
    private final CharacterAnimator animator;

    // Keys
    private final int leftKey;
    private final int rightKey;
    private final int jumpKey;
    private final int healingKey;
    private final int dashKey;
    private final int blockKey;
    private final int lightAttackKey;
    private final int archerExtraLightAttackKey;
    private final int heavyAttackKey;
    private final int ability1Key;
    private final int ability2Key;
    private final int hurtKey;
    private final int deathKey;
    private final int respawnKey;
    private final float spawnX;
    private final boolean mouseAttacks;
    private boolean debugKeys = true;

    private float x;
    private float y;
    private float verticalVelocity;
    private float nextArrowSpeed = ARROW_SPEED;
    private boolean nextArrowPiercing;
    private boolean facingLeft;
    private int health = MAX_HEALTH;
    private boolean isBlocking;
    private CharacterAnimator.State checkedMeleeAttack;
    private boolean meleeHitChecked;
    private final Set<Object> meleeHitTargets =
            Collections.newSetFromMap(new IdentityHashMap<>());

    //Dash & Bash & Heal & Block
    private float dashTimeLeft = 0f;
    private float dashDirection;
    private float dashSpeed = DASH_SPEED;
    private float stunTimeLeft = 0f;
    private float stunDuration = 0.5f;
    private float knockbackVelocityX = 0f;
    private float blockHeldTime = 0f;
    private CharacterAnimator.State swingState;
    private float timeSinceDash = 99f;
    private float dashStartX;
    private boolean healRequested;
    private static final int START_POTIONS = 1;
    private static final float HEAL_HOLD_TIME = 0.8f;   // zo lang ingedrukt houden
    private int potions = START_POTIONS;
    private float healHoldTime = 0f;
    private boolean waitForHealRelease;                  // eerst loslaten voor de volgende
    private float healEffectTime = -1f;
    private boolean barrageRequested;
    private boolean showStunStars;

    public Player(CharacterStats stats, float spawnX, int leftKey, int rightKey, int jumpKey,
                  int healingKey, int dashKey, int blockKey,
                  int lightAttackKey, int heavyAttackKey, int ability1Key, int ability2Key,
                  int hurtKey, int deathKey, int respawnKey, boolean mouseAttacks) {
        this.characterType = stats.characterType;
        this.animator = new CharacterAnimator(stats.characterType);
        this.canBlock = stats.canBlock;
        this.blockCd = createCooldown(stats.blockCd);
        this.dashCd = createCooldown(stats.dashCd);
        this.lightAttackCd = createCooldown(stats.lightAttackCd);
        this.heavyAttackCd = createCooldown(stats.heavyAttackCd);
        this.ability1Cd = createCooldown(stats.ability1Cooldown);
        this.ability2Cd = createCooldown(stats.ability2Cooldown);

        // Place and Keys
        this.spawnX = spawnX;
        this.leftKey = leftKey;
        this.rightKey = rightKey;
        this.jumpKey = jumpKey;
        this.healingKey = healingKey;
        this.dashKey = dashKey;
        this.blockKey = blockKey;
        this.lightAttackKey = lightAttackKey;
        this.archerExtraLightAttackKey = "archer".equals(characterType) ? Input.Keys.SLASH : -1;
        this.heavyAttackKey = heavyAttackKey;
        this.ability1Key = ability1Key;
        this.ability2Key = ability2Key;
        this.hurtKey = hurtKey;
        this.deathKey = deathKey;
        this.respawnKey = respawnKey;
        this.mouseAttacks = mouseAttacks;
    }

    private Cooldown createCooldown(float duration) {
        Cooldown cd = new Cooldown(duration);
        cooldownLijst.add(cd);
        return cd;
    }

    public void reset(float groundY) {
        x = spawnX;
        y = groundY + SPRITE_SIZE / 2f;
        verticalVelocity = 0f;
        networkX = x;
        networkY = y;
        hasNetworkState = false;
        dashTimeLeft = 0f;
        nextArrowSpeed = ARROW_SPEED;
        nextArrowPiercing = false;
        facingLeft = false;
        isBlocking = false;
        timeSinceDash = 99f;
        showStunStars = false;
        checkedMeleeAttack = null;
        meleeHitChecked = false;
        meleeHitTargets.clear();
        health = MAX_HEALTH;
        arrows.clear();
        // cooldownlijst updater
        for (Cooldown cd : cooldownLijst) {
            cd.reset();
        }
        animator.setState(CharacterAnimator.State.IDLE);

        stunTimeLeft = 0f;
        stunDuration = 0.5f;
        knockbackVelocityX = 0f;
        blockHeldTime = 0f;

        healEffectTime = -1f;
        healRequested = false;
    }

    public void takeDamage(int damage) {
        takeDamage(damage, AttackType.NORMAL, 0f);
    }

    public void takeDamage(int damage, AttackType type, float direction) {
        if (remote != null) {
            // speler van de andere computer: die rekent zelf de schade uit
            if (damage > 0 && health > 0) {
                remote.sendDamage(damage, type, direction);
            }
            return;
        }
        if (damage <= 0 || health <= 0) {
            return;
        }
        if (isBlocking) {
            playBlockSound();
            if (type == AttackType.HEAVY) {
                // heavy breekt de block: alleen stun
                isBlocking = false;
                blockHeldTime = 0f;
                blockCd.start();
                applyKnockback(direction, 250f, 0.5f);
                showStunStars = true;
            } else if (type == AttackType.ABILITY) {
                // ability: de helft door de block heen, je blijft blocken
                health = Math.max(0, health - damage / 2);
                if (health == 0) {
                    animator.setState(CharacterAnimator.State.DEATH);
                }
            }
            return;   // NORMAL: helemaal geblokt
        }
        health = Math.max(0, health - damage);
        Sfx.PLAYER_HURT.play();
        animator.setState(health == 0 ? CharacterAnimator.State.DEATH : CharacterAnimator.State.HURT);
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return MAX_HEALTH;
    }
    /** Het schild ging net op tijd omhoog. */
    public boolean isPerfectBlock() {
        return isBlocking && blockHeldTime <= PERFECT_WINDOW;
    }

    /** Net gedasht: een klap van nu gaat mis. */
    /** Voor de blockbalk: loopt leeg tijdens het blocken en weer vol tijdens de cooldown. */
    public float getBlockMeter() {
        if (isBlocking) {
            return Math.max(0f, 1f - blockHeldTime / MAX_BLOCK_TIME);
        }
        return blockCd.duration <= 0f ? 1f : 1f - blockCd.timeLeft / blockCd.duration;
    }

    public boolean isBlockReady() {
        return blockCd.isReady();
    }

    public boolean isPerfectDodge() {
        return health > 0 && timeSinceDash <= PERFECT_WINDOW;
    }

    public float getDashStartX() {
        return dashStartX;
    }

    public boolean isBlocking() {
        return isBlocking;
    }

    public boolean hasStunStars() {
        return showStunStars && stunTimeLeft > 0f;
    }

    public int getStunStarsFrame() {
        float timeStunned = stunDuration - stunTimeLeft;
        return (int) (timeStunned / 0.07f) % 8;   // 8 plaatjes, blijft rondgaan
    }

    public void update(float delta, float groundY, float platformX, float platformY,
                       float platformWidth, float levelWidth) {
        update(delta, groundY, new Platform[]{new Platform(platformX, platformY, platformWidth)}, levelWidth);
    }

    /** Zelfde als hierboven, maar met een willekeurig aantal platforms. */
    public void update(float delta, float groundY, Platform[] platforms, float levelWidth) {
        update(delta, Terrain.flat(groundY), platforms, levelWidth);
    }

    /**
     * Voor echte levels: grond met trappen, plateaus en kuilen. Tegen een hoger stuk grond
     * loop je aan (muur); daar moet je op springen.
     */
    public void update(float delta, Terrain terrain, Platform[] platforms, float levelWidth) {
        if (remote != null) {
            // geen toetsen lezen: schuif soepel naar de laatst ontvangen positie
            float smoothing = Math.min(1f, delta * 18f);
            x += (networkX - x) * smoothing;
            y += (networkY - y) * smoothing;
            if (animator.isState(CharacterAnimator.State.DEATH)) {
                // doodsanimatie hier afmaken, ook als er geen berichten meer komen
                animator.update(delta);
            }
            return;
        }
        for (Cooldown cd : cooldownLijst) {
            cd.update(delta);
        }


        if (animator.isState(CharacterAnimator.State.DEATH)) {
            healHoldTime = 0f;   // dood: heal-balk leeg, niet doorladen
            if (debugKeys && health > 0 && GameApp.isKeyJustPressed(respawnKey)) {
                reset(terrain.groundHeight(spawnX, spawnX));
            } else {
                releaseArrowIfReady(animator.update(delta));
            }
            return;
        }

        if (debugKeys && GameApp.isKeyJustPressed(deathKey)) {
            animator.setState(CharacterAnimator.State.DEATH);
            return;
        }
        
        // Healing
        if (healEffectTime >= 0f) {
            healEffectTime += delta;
            if (healEffectTime > HEAL_EFFECT_TIME) {
                healEffectTime = -1f;
            }
        }

        // Stun en knockback
        float startX = x;   // om terug te zetten als we tegen een muur lopen
        boolean stunned = stunTimeLeft > 0f;
        if (stunned) {
            float fade = stunTimeLeft / stunDuration;
            x += knockbackVelocityX * fade * delta;
            stunTimeLeft -= delta;
        }

        timeSinceDash += delta;

        // Block, niet tijdens stun en max 3 sec hi?
        boolean wantsToBlock = canBlock && !stunned
                && GameApp.isKeyPressed(blockKey) && blockHeldTime < MAX_BLOCK_TIME;
        if (wantsToBlock && blockCd.isReady()) {
            isBlocking = true;
            blockHeldTime += delta;
        } else {
            if (isBlocking) {
                blockCd.start();
            }
            isBlocking = false;
            blockHeldTime = 0f;
        }

        if (isBlocking) {
            animator.setState(CharacterAnimator.State.BLOCK);
        } else if (animator.isState(CharacterAnimator.State.BLOCK)) {
            animator.setState(CharacterAnimator.State.IDLE);
        }

        boolean canStartAttack = !isBlocking && !stunned
                && (animator.isState(CharacterAnimator.State.IDLE)
                || animator.isState(CharacterAnimator.State.WALKING));
        if (debugKeys && GameApp.isKeyJustPressed(hurtKey)) {
            takeDamage(10);
        } else if (canStartAttack && GameApp.isKeyJustPressed(ability1Key) && ability1Cd.isReady()) {
            ability1Cd.start();
            useAbility1();
        } else if (canStartAttack && GameApp.isKeyJustPressed(ability2Key) && ability2Cd.isReady()) {
            ability2Cd.start();
            useAbility2();
        } else if (canStartAttack && GameApp.isKeyJustPressed(heavyAttackKey) && heavyAttackCd.isReady()) {
            animator.setState(CharacterAnimator.State.HEAVY_ATTACK);
            nextArrowSpeed = ARROW_SPEED * 1.25f;
            nextArrowPiercing = false;
            heavyAttackCd.start();
        } else if (canStartAttack && lightAttackCd.isReady() && (GameApp.isKeyJustPressed(lightAttackKey)
                || (archerExtraLightAttackKey != -1 && GameApp.isKeyJustPressed(archerExtraLightAttackKey))
                || (mouseAttacks && GameApp.isButtonJustPressed(Input.Buttons.LEFT)))) {
            animator.setState(CharacterAnimator.State.LIGHT_ATTACK);
            nextArrowSpeed = ARROW_SPEED;
            nextArrowPiercing = false;
            lightAttackCd.start();
        } else if (canStartAttack && GameApp.isKeyJustPressed(dashKey) && dashCd.isReady() && dashTimeLeft <= 0f) {
            dashSpeed = DASH_SPEED;
            animator.setState(CharacterAnimator.State.DASH);
            dashTimeLeft = DASH_DURATION;
            Sfx.DASH.play();
            timeSinceDash = 0f;
            dashStartX = x;
            dashDirection = facingLeft ? -1f : 1f; // voorwaarde ? waarde_als_waar : waarde_als_onwaar (if-else statement)
            dashCd.start();
        }
        updateHealHold(delta, !stunned && !isBlocking);
        playSwingSound();

        // knockback
        if (debugKeys && GameApp.isKeyJustPressed(Input.Keys.K)) {
            applyKnockback(1f, 400f, 0.5f);
        }

        float moveX = 0f;
        if (!stunned && !isBlocking) {
            if (GameApp.isKeyPressed(leftKey)) {
                moveX -= 1f;
            }
            if (GameApp.isKeyPressed(rightKey)) {
                moveX += 1f;
            }
        }

        float feetY = y - SPRITE_SIZE / 2f;
        boolean grounded = feetY <= groundUnderFeet(terrain) + 0.5f || isStandingOnPlatform(feetY, platforms);
        if (grounded && !stunned && GameApp.isKeyJustPressed(jumpKey)) {
            verticalVelocity = JUMP_SPEED;
            Sfx.JUMP.play();
        }


        if (dashTimeLeft > 0f) {
            x += dashDirection * dashSpeed * delta;
            dashTimeLeft -= delta;
        } else if (moveX != 0f) {
            x += moveX * SPEED * delta;
            facingLeft = moveX < 0f;
        }

        // muur: het stuk grond waar we heen willen is te hoog om op te stappen
        if (groundUnderFeet(terrain) > feetY + STEP_HEIGHT) {
            x = startX;
            dashTimeLeft = 0f;
        }

        float previousFeetY = feetY;
        verticalVelocity -= GRAVITY * delta;
        y += verticalVelocity * delta;
        feetY = y - SPRITE_SIZE / 2f;
        Platform landedOn = null;
        if (verticalVelocity <= 0f) {
            for (Platform platform : platforms) {
                if (previousFeetY >= platform.y && feetY <= platform.y
                        && overlapsPlatformHorizontally(platform.x, platform.width)
                        && (landedOn == null || platform.y > landedOn.y)) {
                    landedOn = platform;
                }
            }
        }
        float groundY = groundUnderFeet(terrain);
        if (landedOn != null && landedOn.y >= groundY) {
            y = landedOn.y + SPRITE_SIZE / 2f;
            verticalVelocity = 0f;
        } else if (feetY <= groundY) {
            y = groundY + SPRITE_SIZE / 2f;
            verticalVelocity = 0f;
        }
        x = MathUtils.clamp(x, SPRITE_SIZE / 2f, levelWidth - SPRITE_SIZE / 2f);

        if (animator.isState(CharacterAnimator.State.IDLE)
                || animator.isState(CharacterAnimator.State.WALKING)) {
            animator.setState(moveX != 0f ? CharacterAnimator.State.WALKING : CharacterAnimator.State.IDLE);
        }
        releaseArrowIfReady(animator.update(delta));
    }

    private void useAbility1() {
        if (characterType.equals("archer")) {
            //Piercing shot
            animator.setState(CharacterAnimator.State.ABILITY_1);
            nextArrowSpeed = ARROW_SPEED * 1.5f;
            nextArrowPiercing = true;
        } else if (characterType.equals("knight")) {
            // flame sword
            animator.setState((CharacterAnimator.State.ABILITY_1));
        }
    }

    private void useAbility2() {
        if (characterType.equals("archer")) {
            //arrow rain
            animator.setState(CharacterAnimator.State.ABILITY_2);
            barrageRequested = true;
        } else if (characterType.equals("knight")) {
            // shield bash
            animator.setState(CharacterAnimator.State.ABILITY_2);
            dashSpeed = BASH_SPEED;
            dashTimeLeft = BASH_DURATION;
            dashDirection = facingLeft ? -1f : 1f;
        }
    }


    public void applyKnockback(float direction, float force, float stunTime) {
        if (remote != null) {
            if (health > 0) {
                remote.sendKnockback(direction, force, stunTime);
            }
            return;
        }
        if (health <= 0) {
            return;
        }
        showStunStars = false;
        knockbackVelocityX = direction * force;
        stunTimeLeft = stunTime;
        stunDuration = stunTime;
        dashTimeLeft = 0f;
        animator.setState((CharacterAnimator.State.HURT));
    }

    public boolean consumeBarrageRequest() {
        boolean result = barrageRequested;
        barrageRequested = false;
        return result;
    }

    // healing avavailable and effect
    public boolean consumeHealRequest() {
        boolean result = healRequested;
        healRequested = false;
        return result;
    }

    private void updateHealHold(float delta, boolean allowed) {
        boolean pressed = GameApp.isKeyPressed(healingKey);

        if (!pressed) {
            waitForHealRelease = false;   // losgelaten: volgende mag weer
            healHoldTime = 0f;
            return;
        }
        if (!allowed || potions <= 0 || waitForHealRelease) {
            healHoldTime = 0f;
            return;
        }

        healHoldTime += delta;
        if (healHoldTime >= HEAL_HOLD_TIME) {
            potions--;
            healRequested = true;
            healHoldTime = 0f;
            waitForHealRelease = true;
        }
    }

    public int getPotions() {
        return potions;
    }

    public void addPotion() {          // voor de shop later
        potions++;
    }

    public float getHealHoldProgress() {
        return healHoldTime / HEAL_HOLD_TIME;   // 0 = leeg, 1 = vol
    }

    /**
     * Tekent het potion-flesje (frame 0 van "healPotion") als icoon, gecentreerd op (centerX, centerY).
     * Het flesje zit in dat frame klein linksboven, dus het hele frame wordt vergroot en verschoven.
     * Alleen aanroepen tussen startSpriteRendering() en endSpriteRendering().
     */
    public static void drawPotionIcon(float centerX, float centerY, float size) {
        float scale = size / 14f;                 // het flesje is ~14 px breed in het frame
        float frameSize = 100f * scale;
        GameApp.drawSpritesheetFrame("healPotion", 0, 0,
                centerX - 45f * scale, centerY - 78f * scale, frameSize, frameSize);
    }

    public void receiveHeal(int amount) {
        if (remote != null) {
            if (health > 0) {
                remote.sendHeal(amount);
            }
            return;
        }
        if (health <= 0) {
            return;
        }
        Sfx.HEAL.play();
        health = Math.min(MAX_HEALTH, health + amount);
        healEffectTime = 0f;
    }

    public boolean hasHealEffect() {
        return healEffectTime >= 0f;
    }

    public int getHealPotionFrame() {
        return Math.min((int) (healEffectTime / 0.08f), 10);
    }

    // vanaf het moment dat het vloeistof je hit
    public boolean hasHealGlow() {
        return healEffectTime >= 0.32f;
    }

    public int getHealGlowFrame() {
        return (int) ((healEffectTime - 0.32f) / 0.14f) % 4;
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
        if (remote != null) {
            return;   // komt via het netwerk
        }
        if (animator.isState(CharacterAnimator.State.DEATH)) {
            animator.update(delta);
        }
    }

    public boolean isDeathAnimationFinished() {
        return animator.isState(CharacterAnimator.State.DEATH) && animator.isFinished();
    }

    /** De klap op het schild. */
    public void playBlockSound() {
        Sfx.BLOCK.play();
    }

    /** Zwaardzwaai: eenmalig aan het begin van elke zwaardaanval (de schildstoot is geen zwaai). */
    private void playSwingSound() {
        CharacterAnimator.State state = getMeleeAttackState();
        if (state != swingState && state != null && state != CharacterAnimator.State.ABILITY_2
                && "knight".equals(characterType)) {
            Sfx.SWING.play();
        }
        swingState = state;
    }

    private void releaseArrowIfReady(boolean shouldReleaseArrow) {
        if (shouldReleaseArrow) {
            Sfx.BOW.play();
            float direction = facingLeft ? -1f : 1f;
            arrows.add(new Arrow(
                    x + direction * ARROW_HAND_OFFSET_X,
                    y - SPRITE_FOOT_OFFSET,
                    direction * nextArrowSpeed,
                    nextArrowPiercing
            ));
        }
    }

    private float groundUnderFeet(Terrain terrain) {
        return terrain.groundHeight(x - FOOT_HALF_WIDTH, x + FOOT_HALF_WIDTH);
    }

    /** Zet de speler ergens neer (bv. terug naast een kuil). */
    public void placeAt(float newX, float feetY) {
        x = newX;
        y = feetY + SPRITE_SIZE / 2f;
        networkX = x;
        networkY = y;
        verticalVelocity = 0f;
        dashTimeLeft = 0f;
    }

    /** Schade van de omgeving (spikes): gaat door een block heen. */
    public void hurtByHazard(int damage) {
        if (remote != null || damage <= 0 || health <= 0) {
            return;
        }
        isBlocking = false;
        Sfx.PLAYER_HURT.play();
        health = Math.max(0, health - damage);
        animator.setState(health == 0 ? CharacterAnimator.State.DEATH : CharacterAnimator.State.HURT);
    }

    private boolean isStandingOnPlatform(float feetY, Platform[] platforms) {
        for (Platform platform : platforms) {
            if (Math.abs(feetY - platform.y) < 1f && overlapsPlatformHorizontally(platform.x, platform.width)) {
                return true;
            }
        }
        return false;
    }

    /** Test-toetsen (H = schade, X = dood, R = respawn, K = knockback) aan/uit. */
    public void setDebugKeys(boolean enabled) {
        debugKeys = enabled;
    }

    /** Houdt de speler binnen [minX, maxX] (camera / gesloten arena / poort). */
    public void clampX(float minX, float maxX) {
        x = MathUtils.clamp(x, minX, maxX);
    }

    public boolean isDead() {
        return health <= 0;
    }

    /** Weer tot leven wekken op een plek (bv. na een gewonnen wave). */
    public void revive(float atX, float groundY, int newHealth) {
        reset(groundY);
        x = atX;
        networkX = x;
        health = Math.max(1, Math.min(MAX_HEALTH, newHealth));
        healEffectTime = 0f;
    }

    private boolean overlapsPlatformHorizontally(float platformX, float platformWidth) {
        float playerLeft = x - FOOT_HALF_WIDTH;
        float playerRight = x + FOOT_HALF_WIDTH;
        return playerRight > platformX && playerLeft < platformX + platformWidth;
    }

    public float getX() {
        return x;
    }

    public float getFeetY() {
        return y - SPRITE_SIZE / 2f;
    }

    public float getSpriteY() {
        return y - SPRITE_FOOT_OFFSET;
    }

    public boolean isFacingLeft() {
        return facingLeft;
    }

    public String getCharacterType() {
        return characterType;
    }

    public boolean isShieldBashing() {
        return "knight".equals(characterType)
                && animator.isState(CharacterAnimator.State.ABILITY_2);
    }

    public int tryMeleeHit(Object target, float targetX) {
        CharacterAnimator.State state = getMeleeAttackState();
        if (!"knight".equals(characterType) || state == null) {
            checkedMeleeAttack = null;
            meleeHitChecked = false;
            meleeHitTargets.clear();
            return 0;
        }
        if (state != checkedMeleeAttack) {
            checkedMeleeAttack = state;
            meleeHitChecked = false;
            meleeHitTargets.clear();
        }

        int hitFrame = getMeleeHitFrame(state);
        boolean canHitMultipleTargets = state == CharacterAnimator.State.LIGHT_ATTACK;
        if (animator.getFrame() < hitFrame
                || (canHitMultipleTargets
                ? meleeHitTargets.contains(target)
                : meleeHitChecked)) {
            return 0;
        }

        float distance = targetX - x;
        if (facingLeft != (distance < 0f) || Math.abs(distance) > getMeleeRange(state)) {
            return 0;
        }
        meleeHitTargets.add(target);
        if (!canHitMultipleTargets) {
            meleeHitChecked = true;
        }
        return getMeleeDamage(state);
    }

    private CharacterAnimator.State getMeleeAttackState() {
        if (animator.isState(CharacterAnimator.State.LIGHT_ATTACK)) {
            return CharacterAnimator.State.LIGHT_ATTACK;
        }
        if (animator.isState(CharacterAnimator.State.HEAVY_ATTACK)) {
            return CharacterAnimator.State.HEAVY_ATTACK;
        }
        if (animator.isState(CharacterAnimator.State.ABILITY_1)) {
            return CharacterAnimator.State.ABILITY_1;
        }
        if (animator.isState(CharacterAnimator.State.ABILITY_2)) {
            return CharacterAnimator.State.ABILITY_2;
        }
        return null;
    }

    private int getMeleeHitFrame(CharacterAnimator.State state) {
        switch (state) {
            case LIGHT_ATTACK:
                return 3;
            case HEAVY_ATTACK:
                return 5;
            case ABILITY_1:
                return 6;
            case ABILITY_2:
                return 4;
            default:
                return Integer.MAX_VALUE;
        }
    }

    private float getMeleeRange(CharacterAnimator.State state) {
        switch (state) {
            case LIGHT_ATTACK:
                return 75f;
            case HEAVY_ATTACK:
                return 105f;
            case ABILITY_1:
                return 130f;
            case ABILITY_2:
                return 90f;
            default:
                return 0f;
        }
    }

    private int getMeleeDamage(CharacterAnimator.State state) {
        switch (state) {
            case LIGHT_ATTACK:
                return 15;
            case HEAVY_ATTACK:
                return 25;
            case ABILITY_1:
                return 30;
            case ABILITY_2:
                return 20;
            default:
                return 0;
        }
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

    public void consumeArrow(Arrow arrow) {
        arrows.remove(arrow);
    }

    // ---------------- Multiplayer ----------------

    public void setRemoteControl(RemoteControl remote) {
        this.remote = remote;
    }

    public boolean isRemote() {
        return remote != null;
    }

    /** Alles wat de andere computer nodig heeft om deze speler te tekenen, als tekst. */
    public void writeNetworkState(StringBuilder sb) {
        sb.append(x).append(' ').append(y).append(' ')
                .append(facingLeft ? 1 : 0).append(' ')
                .append(animator.getState().ordinal()).append(' ')
                .append(animator.getAnimationTime()).append(' ')
                .append(health).append(' ')
                .append(isBlocking ? 1 : 0).append(' ')
                .append(showStunStars ? 1 : 0).append(' ')
                .append(stunTimeLeft).append(' ')
                .append(stunDuration).append(' ')
                .append(healEffectTime).append(' ')
                .append(arrows.size());
        for (Arrow arrow : arrows) {
            sb.append(' ').append(arrow.x).append(' ').append(arrow.y)
                    .append(' ').append(arrow.velocityX).append(' ').append(arrow.piercing ? 1 : 0);
        }
    }

    /** Tegenhanger van writeNetworkState: zet de ontvangen toestand over deze (remote) speler. */
    public void applyNetworkState(String[] parts, int i) {
        float newX = Float.parseFloat(parts[i++]);
        float newY = Float.parseFloat(parts[i++]);
        boolean firstState = !hasNetworkState;
        hasNetworkState = true;
        networkX = newX;
        networkY = newY;
        if (firstState || Math.abs(newX - x) > 300f) {
            x = newX;   // niet over het hele level heen glijden (bv. na respawn)
            y = newY;
        }
        facingLeft = parts[i++].equals("1");
        CharacterAnimator.State state = CharacterAnimator.State.values()[Integer.parseInt(parts[i++])];
        animator.applyNetworkState(state, Float.parseFloat(parts[i++]));
        health = Integer.parseInt(parts[i++]);
        isBlocking = parts[i++].equals("1");
        showStunStars = parts[i++].equals("1");
        stunTimeLeft = Float.parseFloat(parts[i++]);
        stunDuration = Float.parseFloat(parts[i++]);
        healEffectTime = Float.parseFloat(parts[i++]);
        int arrowCount = Integer.parseInt(parts[i++]);
        arrows.clear();
        for (int a = 0; a < arrowCount; a++) {
            arrows.add(new Arrow(Float.parseFloat(parts[i++]), Float.parseFloat(parts[i++]),
                    Float.parseFloat(parts[i++]), parts[i++].equals("1")));
        }
    }
}
