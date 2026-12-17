package nl.saxion.game.yourgamename;

import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;

import java.util.List;

/**
 * Alle vijanden van de levels in één klasse; het soort ({@link Kind}) bepaalt plaatjes, stats en gedrag.
 * <ul>
 *     <li>SKELETON - zwaard en schild, kan blokken</li>
 *     <li>GREATSWORD_SKELETON - traag, hard, laat zich niet door kleine tikjes onderbreken</li>
 *     <li>SKELETON_ARCHER - houdt afstand en schiet pijlen</li>
 *     <li>BAT - vliegt boven de spelers en duikt naar beneden om te bijten</li>
 *     <li>WEREWOLF / WEREBEAR - bewaken een eigen gebied (stationed)</li>
 * </ul>
 */
public final class Monster {

    public enum Kind { SKELETON, GREATSWORD_SKELETON, SKELETON_ARCHER, BAT, WEREWOLF, WEREBEAR }

    /** Een pijl van een skeleton archer. */
    public static final class Projectile {
        private float x;
        private final float y;
        private final float velocityX;
        private final int damage;
        private boolean alive = true;

        Projectile(float x, float y, float velocityX, int damage) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.damage = damage;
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

        public boolean isAlive() {
            return alive;
        }

        /** Beweegt de pijl en raakt eventueel een speler. */
        public void update(float delta, Player[] players, float minX, float maxX) {
            x += velocityX * delta;
            if (x < minX || x > maxX) {
                alive = false;
                return;
            }
            for (Player player : players) {
                if (player.getHealth() > 0
                        && Math.abs(player.getX() - x) <= 26f
                        && y >= player.getFeetY() - 10f && y <= player.getFeetY() + 55f) {
                    float direction = Math.signum(velocityX);
                    boolean wasBlocking = player.isBlocking();
                    player.takeDamage(damage, Player.AttackType.NORMAL, direction);
                    if (!wasBlocking && player.getHealth() > 0) {
                        player.applyKnockback(direction, 180f, 0.15f);
                    }
                    alive = false;
                    return;
                }
            }
        }
    }

    // ---------------- animatie- en aanval-definities ----------------

    private static final class Anim {
        final String key;
        final String path;
        final int frames;
        final float frameTime;
        final boolean loops;

        Anim(String key, String path, int frames, float frameTime, boolean loops) {
            this.key = key;
            this.path = path;
            this.frames = frames;
            this.frameTime = frameTime;
            this.loops = loops;
        }

        float duration() {
            return frames * frameTime;
        }
    }

    private static final class Attack {
        final Anim anim;
        final int hitFrame;
        final float range;
        final int damage;
        final Player.AttackType type;
        final float knockback;
        boolean bothSides;      // raakt aan beide kanten (werebear grondaanval)
        int lungeFrom = -1;     // tijdens deze frames naar voren springen (werewolf)
        int lungeTo = -1;
        float lungeSpeed;

        Attack(Anim anim, int hitFrame, float range, int damage, Player.AttackType type, float knockback) {
            this.anim = anim;
            this.hitFrame = hitFrame;
            this.range = range;
            this.damage = damage;
            this.type = type;
            this.knockback = knockback;
        }

        Attack bothSides() {
            bothSides = true;
            return this;
        }

        Attack lunge(int from, int to, float speed) {
            lungeFrom = from;
            lungeTo = to;
            lungeSpeed = speed;
            return this;
        }
    }

    private static final class Def {
        String name;
        int maxHealth;
        float speed;
        float size = 200f;
        float hitHalfWidth = 38f;
        float attackCooldown;
        int poise;              // schade onder deze waarde onderbreekt de vijand niet
        float weight = 1f;      // 1 = normale knockback, lager = zwaarder
        boolean flying;
        boolean ranged;
        boolean canBlock;
        Anim idle;
        Anim walk;
        Anim hurt;
        Anim death;
        Anim block;
        Attack[] attacks;
    }

    private static final Def[] DEFS = new Def[Kind.values().length];

    private static Anim anim(String key, String path, int frames, float frameTime, boolean loops) {
        return new Anim(key, path, frames, frameTime, loops);
    }

    static {
        String s = "sprites/skeleton/Skeleton_";
        Def skeleton = new Def();
        skeleton.name = "Skeleton";
        skeleton.maxHealth = 60;
        skeleton.speed = 85f;
        skeleton.attackCooldown = 1.4f;
        skeleton.canBlock = true;
        skeleton.idle = anim("mSkelIdle", s + "Idle.png", 6, 0.13f, true);
        skeleton.walk = anim("mSkelWalk", s + "Walk.png", 8, 0.1f, true);
        skeleton.hurt = anim("mSkelHurt", s + "Hurt.png", 4, 0.1f, false);
        skeleton.death = anim("mSkelDeath", s + "Death.png", 4, 0.15f, false);
        skeleton.block = anim("mSkelBlock", s + "Block.png", 4, 0.08f, false);
        skeleton.attacks = new Attack[]{
                new Attack(anim("mSkelAtk1", s + "Attack01.png", 6, 0.1f, false), 3, 72f, 8,
                        Player.AttackType.NORMAL, 260f),
                new Attack(anim("mSkelAtk2", s + "Attack02.png", 7, 0.1f, false), 3, 88f, 10,
                        Player.AttackType.NORMAL, 300f)
        };
        DEFS[Kind.SKELETON.ordinal()] = skeleton;

        String g = "sprites/greatsword-skeleton/Greatsword_Skeleton_";
        Def greatsword = new Def();
        greatsword.name = "Greatsword Skeleton";
        greatsword.maxHealth = 110;
        greatsword.speed = 70f;
        greatsword.attackCooldown = 1.9f;
        greatsword.poise = 20;
        greatsword.weight = 0.7f;
        greatsword.hitHalfWidth = 42f;
        greatsword.idle = anim("mGreatIdle", g + "Idle.png", 6, 0.13f, true);
        greatsword.walk = anim("mGreatWalk", g + "Walk.png", 9, 0.1f, true);
        greatsword.hurt = anim("mGreatHurt", g + "Hurt.png", 4, 0.12f, false);
        greatsword.death = anim("mGreatDeath", g + "Death.png", 4, 0.18f, false);
        greatsword.attacks = new Attack[]{
                new Attack(anim("mGreatAtk1", g + "Attack01.png", 9, 0.1f, false), 5, 115f, 13,
                        Player.AttackType.NORMAL, 380f),
                new Attack(anim("mGreatAtk2", g + "Attack02.png", 12, 0.1f, false), 7, 190f, 18,
                        Player.AttackType.HEAVY, 420f),
                new Attack(anim("mGreatAtk3", g + "Attack03.png", 8, 0.1f, false), 5, 100f, 15,
                        Player.AttackType.ABILITY, 380f)
        };
        DEFS[Kind.GREATSWORD_SKELETON.ordinal()] = greatsword;

        String a = "sprites/skeleton-archer/Skeleton_Archer_";
        Def archer = new Def();
        archer.name = "Skeleton Archer";
        archer.maxHealth = 45;
        archer.speed = 80f;
        archer.attackCooldown = 2.3f;
        archer.ranged = true;
        archer.idle = anim("mArchIdle", a + "Idle.png", 6, 0.13f, true);
        archer.walk = anim("mArchWalk", a + "Walk.png", 8, 0.1f, true);
        archer.hurt = anim("mArchHurt", a + "Hurt.png", 4, 0.1f, false);
        archer.death = anim("mArchDeath", a + "Death.png", 4, 0.15f, false);
        archer.attacks = new Attack[]{
                new Attack(anim("mArchAtk", a + "Attack.png", 9, 0.1f, false), 6, 0f, 9,
                        Player.AttackType.NORMAL, 0f)
        };
        DEFS[Kind.SKELETON_ARCHER.ordinal()] = archer;

        String b = "sprites/bat/Bat_";
        Def bat = new Def();
        bat.name = "Bat";
        bat.maxHealth = 25;
        bat.speed = 150f;
        bat.attackCooldown = 1.9f;
        bat.flying = true;
        bat.hitHalfWidth = 34f;
        bat.idle = anim("mBatFly", b + "Flying.png", 6, 0.08f, true);
        bat.walk = bat.idle;
        bat.hurt = anim("mBatHurt", b + "Hurt.png", 4, 0.1f, false);
        bat.death = anim("mBatDeath", b + "Death.png", 4, 0.14f, false);
        bat.attacks = new Attack[]{
                new Attack(anim("mBatAtk1", b + "Attack01.png", 6, 0.09f, false), 3, 55f, 6,
                        Player.AttackType.NORMAL, 160f),
                new Attack(anim("mBatAtk2", b + "Attack02.png", 7, 0.09f, false), 4, 55f, 8,
                        Player.AttackType.NORMAL, 160f)
        };
        DEFS[Kind.BAT.ordinal()] = bat;

        String w = "sprites/werewolf/Werewolf_";
        Def wolf = new Def();
        wolf.name = "Werewolf";
        wolf.maxHealth = 180;
        wolf.speed = 165f;
        wolf.size = 210f;
        wolf.attackCooldown = 1.3f;
        wolf.poise = 25;
        wolf.weight = 0.6f;
        wolf.hitHalfWidth = 42f;
        wolf.idle = anim("mWolfIdle", w + "Idle.png", 6, 0.12f, true);
        wolf.walk = anim("mWolfWalk", w + "Walk.png", 8, 0.07f, true);
        wolf.hurt = anim("mWolfHurt", w + "Hurt.png", 4, 0.1f, false);
        wolf.death = anim("mWolfDeath", w + "Death.png", 4, 0.18f, false);
        wolf.attacks = new Attack[]{
                new Attack(anim("mWolfAtk1", w + "Attack01.png", 9, 0.08f, false), 5, 85f, 12,
                        Player.AttackType.NORMAL, 320f),
                new Attack(anim("mWolfAtk2", w + "Attack02.png", 13, 0.08f, false), 8, 110f, 18,
                        Player.AttackType.HEAVY, 420f).lunge(4, 7, 380f)
        };
        DEFS[Kind.WEREWOLF.ordinal()] = wolf;

        String r = "sprites/werebear/Werebear_";
        Def bear = new Def();
        bear.name = "Werebear";
        bear.maxHealth = 280;
        bear.speed = 75f;
        bear.size = 230f;
        bear.attackCooldown = 2.0f;
        bear.poise = 30;
        bear.weight = 0.35f;
        bear.hitHalfWidth = 52f;
        bear.idle = anim("mBearIdle", r + "Idle.png", 6, 0.14f, true);
        bear.walk = anim("mBearWalk", r + "Walk.png", 8, 0.11f, true);
        bear.hurt = anim("mBearHurt", r + "Hurt.png", 4, 0.12f, false);
        bear.death = anim("mBearDeath", r + "Death.png", 4, 0.2f, false);
        bear.attacks = new Attack[]{
                new Attack(anim("mBearAtk1", r + "Attack01.png", 9, 0.1f, false), 5, 95f, 16,
                        Player.AttackType.NORMAL, 380f),
                new Attack(anim("mBearAtk2", r + "Attack02.png", 13, 0.09f, false), 4, 100f, 22,
                        Player.AttackType.HEAVY, 460f),
                new Attack(anim("mBearAtk3", r + "Attack03.png", 9, 0.1f, false), 5, 135f, 18,
                        Player.AttackType.ABILITY, 400f).bothSides()
        };
        DEFS[Kind.WEREBEAR.ordinal()] = bear;
    }

    public static void loadAssets() {
        forEachAnim(true);
        GameApp.addTexture("mArrow", "sprites/skeleton-archer/Arrow03.png",
                com.badlogic.gdx.graphics.Texture.TextureFilter.Nearest);
    }

    public static void disposeAssets() {
        forEachAnim(false);
        GameApp.disposeTexture("mArrow");
    }

    private static void forEachAnim(boolean load) {
        for (Def def : DEFS) {
            Anim[] anims = {def.idle, def.walk, def.hurt, def.death, def.block};
            for (Anim anim : anims) {
                loadOrDispose(anim, load);
            }
            for (Attack attack : def.attacks) {
                loadOrDispose(attack.anim, load);
            }
        }
    }

    private static void loadOrDispose(Anim anim, boolean load) {
        if (anim == null) {
            return;
        }
        if (load && !GameApp.hasSpritesheet(anim.key)) {
            GameApp.addSpriteSheet(anim.key, anim.path, 100, 100);
        } else if (!load && GameApp.hasSpritesheet(anim.key)) {
            GameApp.disposeSpritesheet(anim.key);
        }
    }

    // ---------------- gedrag ----------------

    private static final float GROUND_VERTICAL_RANGE = 65f;   // hoe hoog een speler mag staan om geraakt te worden
    private static final float ARROW_SPEED = 470f;
    private static final float BAT_HOVER_HEIGHT = 115f;
    private static final float CORPSE_TIME = 1.6f;
    private static final float SPAWN_FADE_TIME = 0.4f;
    private static final float PROVOKED_TIME = 4f;
    private static final float PROVOKED_LEASH = 140f;   // hoe ver buiten zijn gebied hij achtervolgt
    private static final float NORMAL_LEASH = 100f;

    private final Kind kind;
    private final Def def;
    private final boolean stationed;
    private final float homeLeft;
    private final float homeRight;

    private float x;
    private float y;                // vliegend: hoogte van het lijf; op de grond niet gebruikt
    private float groundY;
    private int health;
    private Anim animation;
    private float animationTime;
    private int frame;
    private boolean facingLeft = true;
    private Attack attack;
    private boolean attackHit;
    private int nextAttack;
    private float attackCooldown;
    private float knockbackVelocityX;
    private float knockbackTimeLeft;
    private float knockbackDuration;
    private float stunTimeLeft;
    private float stunDuration;
    private float blockTimeLeft;
    private float blockCooldown;
    private boolean blockAfterHurt;
    private float hurtFlash;
    private float spawnTime;
    private float corpseTime;
    private float fallVelocity;
    private float patrolTarget;
    private float patrolPause;
    private float provokedTime;
    private float bobTime;
    private float hoverSide = 1f;
    private boolean confined;       // eenmaal in beeld: niet meer uit beeld lopen

    /** Een vijand uit een wave (loopt/vliegt gewoon op de spelers af). */
    public Monster(Kind kind, float x, float groundY) {
        this(kind, x, groundY, false, 0f, 0f);
    }

    /** Een vijand die een eigen gebied bewaakt (werewolf / werebear). */
    public static Monster stationed(Kind kind, float groundY, float areaLeft, float areaRight) {
        return new Monster(kind, (areaLeft + areaRight) / 2f, groundY, true, areaLeft, areaRight);
    }

    private Monster(Kind kind, float x, float groundY, boolean stationed, float homeLeft, float homeRight) {
        this.kind = kind;
        this.def = DEFS[kind.ordinal()];
        this.stationed = stationed;
        this.homeLeft = homeLeft;
        this.homeRight = homeRight;
        this.x = x;
        this.groundY = groundY;
        this.y = groundY + BAT_HOVER_HEIGHT + 120f;
        this.health = def.maxHealth;
        this.animation = def.idle;
        this.patrolTarget = x;
        this.nextAttack = MathUtils.random(def.attacks.length - 1);
        this.attackCooldown = 0.6f;
        this.bobTime = MathUtils.random(6f);
        this.hoverSide = MathUtils.randomBoolean() ? 1f : -1f;
    }

    public void update(float delta, Player[] players, List<Projectile> projectiles) {
        spawnTime += delta;
        hurtFlash = Math.max(0f, hurtFlash - delta);
        bobTime += delta;

        if (health <= 0) {
            updateKnockback(delta);
            if (def.flying && y > groundY + 20f) {
                fallVelocity += 1400f * delta;
                y = Math.max(groundY + 20f, y - fallVelocity * delta);
            }
            corpseTime += delta;
            advanceAnimation(delta);
            return;
        }

        updateKnockback(delta);
        attackCooldown = Math.max(0f, attackCooldown - delta);
        blockCooldown = Math.max(0f, blockCooldown - delta);
        provokedTime = Math.max(0f, provokedTime - delta);

        if (stunTimeLeft > 0f) {
            stunTimeLeft = Math.max(0f, stunTimeLeft - delta);
            if (animation != def.hurt) {
                setAnimation(def.idle);
            }
            advanceAnimation(delta);
            return;
        }
        if (animation == def.hurt) {
            advanceAnimation(delta);
            return;
        }
        if (blockTimeLeft > 0f) {
            blockTimeLeft -= delta;
            setAnimation(def.block);
            advanceAnimation(delta);
            if (blockTimeLeft <= 0f) {
                setAnimation(def.idle);
            }
            return;
        }

        if (def.flying) {
            updateBat(delta, players);
        } else if (def.ranged) {
            updateArcher(delta, players, projectiles);
        } else {
            updateMelee(delta, players);
        }
    }

    // ---- lopende vechters (skeleton, greatsword, werewolf, werebear) ----

    private void updateMelee(float delta, Player[] players) {
        if (attack != null) {
            updateAttack(delta, players);
            return;
        }
        Player target = findTarget(players);
        if (target == null) {
            if (stationed) {
                patrol(delta);
            } else {
                setAnimation(def.idle);
            }
            advanceAnimation(delta);
            return;
        }

        float distance = target.getX() - x;
        facingLeft = distance < 0f;
        Attack planned = def.attacks[nextAttack];
        if (Math.abs(distance) <= planned.range * 0.9f && attackCooldown <= 0f) {
            startAttack(planned);
            updateAttack(delta, players);
            return;
        }
        if (Math.abs(distance) > planned.range * 0.7f) {
            float before = x;
            x += Math.signum(distance) * def.speed * delta;
            x = clampToLeash(x);
            setAnimation(x != before ? def.walk : def.idle);
        } else {
            setAnimation(def.idle);
        }
        advanceAnimation(delta);
    }

    private void patrol(float delta) {
        if (patrolPause > 0f) {
            patrolPause -= delta;
            setAnimation(def.idle);
            return;
        }
        float distance = patrolTarget - x;
        if (Math.abs(distance) < 6f) {
            patrolPause = MathUtils.random(0.8f, 2.2f);
            patrolTarget = MathUtils.random(homeLeft, homeRight);
            setAnimation(def.idle);
            return;
        }
        facingLeft = distance < 0f;
        x += Math.signum(distance) * def.speed * 0.45f * delta;
        setAnimation(def.walk);
    }

    private float clampToLeash(float value) {
        if (!stationed) {
            return value;
        }
        float leash = provokedTime > 0f ? PROVOKED_LEASH : NORMAL_LEASH;
        return MathUtils.clamp(value, homeLeft - leash, homeRight + leash);
    }

    // ---- skeleton archer: houdt afstand en schiet ----

    private void updateArcher(float delta, Player[] players, List<Projectile> projectiles) {
        if (attack != null) {
            float previous = animationTime;
            animationTime += delta;
            frame = Math.min((int) (animationTime / attack.anim.frameTime), attack.anim.frames - 1);
            float hitTime = attack.hitFrame * attack.anim.frameTime;
            if (!attackHit && previous < hitTime && animationTime >= hitTime) {
                attackHit = true;
                float direction = facingLeft ? -1f : 1f;
                projectiles.add(new Projectile(x + direction * 40f, groundY + 18f,
                        direction * ARROW_SPEED, attack.damage));
            }
            if (animationTime >= attack.anim.duration()) {
                attack = null;
                setAnimation(def.idle);
            }
            return;
        }

        Player target = findTarget(players);
        if (target == null) {
            setAnimation(def.idle);
            advanceAnimation(delta);
            return;
        }
        float distance = target.getX() - x;
        float abs = Math.abs(distance);
        if (abs < 230f && attackCooldown > 0.6f) {
            // te dichtbij: achteruit lopen
            facingLeft = distance > 0f;
            x -= Math.signum(distance) * def.speed * 0.85f * delta;
            setAnimation(def.walk);
        } else if (abs > 560f) {
            facingLeft = distance < 0f;
            x += Math.signum(distance) * def.speed * delta;
            setAnimation(def.walk);
        } else {
            facingLeft = distance < 0f;
            if (attackCooldown <= 0f) {
                startAttack(def.attacks[0]);
                return;
            }
            setAnimation(def.idle);
        }
        advanceAnimation(delta);
    }

    // ---- bat: zweeft boven een speler en duikt ----

    private void updateBat(float delta, Player[] players) {
        Player target = findTarget(players);
        if (attack != null) {
            if (target != null) {
                // tijdens de aanval naar de speler toe duiken
                float diveX = target.getX() - (facingLeft ? -28f : 28f);
                float diveY = target.getFeetY() + 22f;
                float maxStepX = def.speed * 2.2f * delta;
                float maxStepY = 520f * delta;
                x += MathUtils.clamp(diveX - x, -maxStepX, maxStepX);
                y += MathUtils.clamp(diveY - y, -maxStepY, maxStepY);
            }
            updateAttack(delta, players);
            return;
        }
        float hoverX;
        float hoverY;
        if (target == null) {
            hoverX = x;
            hoverY = groundY + BAT_HOVER_HEIGHT + 120f;
        } else {
            hoverX = target.getX() + hoverSide * 110f;
            hoverY = target.getFeetY() + BAT_HOVER_HEIGHT;
            float distance = target.getX() - x;
            facingLeft = distance < 0f;
            if (Math.abs(distance) < 150f && Math.abs(y - hoverY) < 60f && attackCooldown <= 0f) {
                startAttack(def.attacks[nextAttack]);
                updateAttack(delta, players);
                return;
            }
        }
        hoverY += MathUtils.sin(bobTime * 4f) * 14f;
        float dx = hoverX - x;
        float dy = hoverY - y;
        x += MathUtils.clamp(dx, -def.speed * delta, def.speed * delta);
        y += MathUtils.clamp(dy, -def.speed * delta, def.speed * delta);
        setAnimation(def.idle);
        advanceAnimation(delta);
    }

    // ---- gedeelde aanval-logica ----

    private void startAttack(Attack chosen) {
        attack = chosen;
        setAnimation(chosen.anim);
        attackHit = false;
        attackCooldown = def.attackCooldown * MathUtils.random(0.85f, 1.25f);
        nextAttack = MathUtils.random(def.attacks.length - 1);
        hoverSide = -hoverSide;
    }

    private void updateAttack(float delta, Player[] players) {
        float previous = animationTime;
        animationTime += delta;
        frame = Math.min((int) (animationTime / attack.anim.frameTime), attack.anim.frames - 1);

        if (frame >= attack.lungeFrom && frame <= attack.lungeTo) {
            x = clampToLeash(x + (facingLeft ? -1f : 1f) * attack.lungeSpeed * delta);
        }

        float hitTime = attack.hitFrame * attack.anim.frameTime;
        if (!attackHit && previous < hitTime && animationTime >= hitTime) {
            attackHit = true;
            for (Player player : players) {
                if (canHit(player)) {
                    boolean wasBlocking = player.isBlocking();
                    float direction = player.getX() < x ? -1f : 1f;
                    player.takeDamage(attack.damage, attack.type, direction);
                    if (player.getHealth() > 0 && !wasBlocking && attack.knockback > 0f) {
                        player.applyKnockback(direction, attack.knockback, 0.3f);
                    }
                }
            }
        }
        if (animationTime >= attack.anim.duration()) {
            attack = null;
            setAnimation(def.idle);
        }
    }

    private boolean canHit(Player player) {
        if (player.getHealth() <= 0) {
            return false;
        }
        float distance = player.getX() - x;
        if (def.flying) {
            return Math.abs(distance) <= attack.range
                    && Math.abs(player.getFeetY() + 22f - y) <= 55f;
        }
        if (Math.abs(player.getFeetY() - groundY) > GROUND_VERTICAL_RANGE) {
            return false;
        }
        boolean inFront = attack.bothSides || (facingLeft ? distance <= 15f : distance >= -15f);
        return inFront && Math.abs(distance) <= attack.range;
    }

    private Player findTarget(Player[] players) {
        Player nearest = null;
        float nearestDistance = Float.MAX_VALUE;
        for (Player player : players) {
            if (player.getHealth() <= 0) {
                continue;
            }
            if (!def.flying && Math.abs(player.getFeetY() - groundY) > GROUND_VERTICAL_RANGE) {
                continue;   // staat op een platform: daar kunnen we niet bij
            }
            if (stationed && provokedTime <= 0f
                    && (player.getX() < homeLeft - 80f || player.getX() > homeRight + 80f)) {
                continue;   // buiten ons gebied
            }
            float distance = Math.abs(player.getX() - x);
            if (distance < nearestDistance) {
                nearest = player;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private void updateKnockback(float delta) {
        if (knockbackTimeLeft > 0f) {
            float fade = knockbackTimeLeft / knockbackDuration;
            x = clampToLeash(x + knockbackVelocityX * fade * delta);   // niet van zijn plateau af
            knockbackTimeLeft = Math.max(0f, knockbackTimeLeft - delta);
        }
    }

    private void advanceAnimation(float delta) {
        animationTime += delta;
        if (animation.loops) {
            frame = (int) (animationTime / animation.frameTime) % animation.frames;
        } else {
            frame = Math.min((int) (animationTime / animation.frameTime), animation.frames - 1);
            if (animationTime >= animation.duration() && health > 0 && animation != def.block) {
                setAnimation(def.idle);
                if (blockAfterHurt) {
                    blockAfterHurt = false;
                    raiseShield(1.1f);
                }
            }
        }
    }

    private void setAnimation(Anim next) {
        if (animation != next) {
            animation = next;
            animationTime = 0f;
            frame = 0;
        }
    }

    private void raiseShield(float duration) {
        blockTimeLeft = duration;
        blockCooldown = 3.2f;
        setAnimation(def.block);
    }

    // ---------------- van buitenaf: schade, stun, blokken ----------------

    /**
     * @param direction  richting waarin de klap duwt (-1 links, 1 rechts, 0 = geen)
     * @param guardBreak zware klap (heavy / shield bash) breekt een schild
     * @return de schade die echt is gedaan (0 = geblokt of al dood)
     */
    public int takeDamage(int damage, float direction, boolean guardBreak) {
        if (damage <= 0 || health <= 0) {
            return 0;
        }
        if (stationed) {
            provokedTime = PROVOKED_TIME;
        }
        if (blockTimeLeft > 0f && hitsFront(direction)) {
            if (guardBreak) {
                blockTimeLeft = 0f;
                stun(0.8f);
                setAnimation(def.hurt);
            } else {
                applyKnockback(direction, 120f, 0.12f);
            }
            return 0;
        }

        health = Math.max(0, health - damage);
        hurtFlash = 0.12f;
        if (health == 0) {
            attack = null;
            blockTimeLeft = 0f;
            setAnimation(def.death);
            float dir = direction == 0f ? (facingLeft ? 1f : -1f) : direction;
            knockbackVelocityX = Math.signum(dir) * 180f;
            knockbackTimeLeft = 0.2f;
            knockbackDuration = 0.2f;
            return damage;
        }
        if (damage >= def.poise) {
            attack = null;
            setAnimation(def.hurt);
            applyKnockback(direction, 300f * def.weight, 0.25f);
            if (def.canBlock && blockCooldown <= 0f && MathUtils.random() < 0.45f) {
                blockAfterHurt = true;
                if (direction != 0f) {
                    facingLeft = direction > 0f;   // naar de aanvaller toe draaien
                }
            }
        } else {
            applyKnockback(direction, 120f * def.weight, 0.12f);
        }
        return damage;
    }

    private boolean hitsFront(float pushDirection) {
        if (pushDirection == 0f) {
            return true;   // regen van boven: schild houdt het tegen
        }
        // de klap duwt naar rechts = aanvaller staat links = we moeten naar links kijken
        return facingLeft == (pushDirection > 0f);
    }

    /** Een pijl of aanval komt eraan van threatX: een skeleton met schild kan dan blokken. */
    public void considerBlock(float threatX) {
        if (!def.canBlock || health <= 0 || attack != null || blockTimeLeft > 0f
                || blockCooldown > 0f || stunTimeLeft > 0f || animation == def.hurt) {
            return;
        }
        blockCooldown = 1.2f;   // niet elke frame opnieuw dobbelen
        if (MathUtils.random() < 0.4f) {
            facingLeft = threatX < x;
            raiseShield(1.0f);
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
        attack = null;
        stunTimeLeft = duration;
        stunDuration = duration;
    }

    /** Twee vijanden niet precies op elkaar laten staan. */
    public void separateFrom(Monster other) {
        if (def.flying != other.def.flying || health <= 0 || other.health <= 0) {
            return;
        }
        float dx = other.x - x;
        float minDistance = 46f;
        if (Math.abs(dx) < minDistance) {
            float push = (minDistance - Math.abs(dx)) * 0.5f;
            float dir = dx == 0f ? (MathUtils.randomBoolean() ? 1f : -1f) : Math.signum(dx);
            if (attack == null) {
                x -= dir * push;
            }
            if (other.attack == null) {
                other.x += dir * push;
            }
        }
    }

    public void clampX(float minX, float maxX) {
        x = MathUtils.clamp(x, minX, maxX);
    }

    /**
     * Wave-vijanden komen van buiten beeld binnen; zodra ze in beeld zijn blijven ze daar
     * (anders loopt een archer achteruit het scherm uit).
     */
    public void keepInside(float minX, float maxX) {
        if (!confined && x >= minX && x <= maxX) {
            confined = true;
        }
        if (confined) {
            clampX(minX, maxX);
        }
    }

    // ---------------- tekenen ----------------

    public void draw() {
        float alpha = Math.min(1f, spawnTime / SPAWN_FADE_TIME);
        if (health <= 0 && corpseTime > CORPSE_TIME - 0.5f) {
            alpha = Math.max(0f, (CORPSE_TIME - corpseTime) / 0.5f);
        }
        boolean tinted = alpha < 1f || hurtFlash > 0f;
        if (tinted) {
            float gb = hurtFlash > 0f ? 0.45f : 1f;
            GameApp.getSpriteBatch().setColor(1f, gb, gb, alpha);
        }
        GameApp.drawSpritesheetFrameCentered(animation.key, 0, frame, x, getSpriteY(),
                def.size, def.size, 0f, facingLeft, false);
        if (tinted) {
            GameApp.getSpriteBatch().setColor(1f, 1f, 1f, 1f);
        }
        if (isStunned()) {
            int starsFrame = (int) ((stunDuration - stunTimeLeft) / 0.07f) % 8;
            GameApp.drawSpritesheetFrameCentered("stunStars", 0, starsFrame,
                    x, getSpriteY() + 45f, 200f, 200f, 0f, false, false);
        }
    }

    // ---------------- getters ----------------

    public Kind getKind() {
        return kind;
    }

    public String getName() {
        return def.name;
    }

    public float getX() {
        return x;
    }

    /** Midden van het lijf (voor pijlen en zwaarden). */
    public float getBodyY() {
        return def.flying ? y : groundY + 16f;
    }

    public float getSpriteY() {
        return def.flying ? y - 18f : groundY + def.size * 0.07f;
    }

    /** Waar de levensbalk komt. */
    public float getTopY() {
        return def.flying ? y + 45f : groundY + def.size * 0.42f;
    }

    public float getHitHalfWidth() {
        return def.hitHalfWidth;
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return def.maxHealth;
    }

    public boolean isAlive() {
        return health > 0;
    }

    public boolean isFlying() {
        return def.flying;
    }

    public boolean isStationed() {
        return stationed;
    }

    public boolean isStunned() {
        return health > 0 && stunTimeLeft > 0f;
    }

    public boolean isBlocking() {
        return health > 0 && blockTimeLeft > 0f;
    }

    /** Aan het vechten (of net geraakt): dan laten we de levensbalk zien. */
    public boolean isEngaged() {
        return !stationed || provokedTime > 0f || attack != null || health < def.maxHealth;
    }

    /** Lijk is uitgefaded en mag uit de lijst. */
    public boolean isRemovable() {
        return health <= 0 && corpseTime >= CORPSE_TIME;
    }
}
