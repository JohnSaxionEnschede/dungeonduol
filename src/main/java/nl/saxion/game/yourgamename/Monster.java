package nl.saxion.game.yourgamename;

import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Alle vijanden van de levels in één klasse; het soort ({@link Kind}) bepaalt plaatjes, stats en gedrag.
 * <ul>
 *     <li>SKELETON - zwaard en schild, kan blokken</li>
 *     <li>GREATSWORD_SKELETON - traag, hard, laat zich niet door kleine tikjes onderbreken</li>
 *     <li>SKELETON_ARCHER - houdt afstand en schiet pijlen</li>
 *     <li>BAT - vliegt boven de spelers en duikt naar beneden om te bijten</li>
 *     <li>WEREWOLF / WEREBEAR - bewaken een eigen gebied (stationed)</li>
 *     <li>SLIME - traag en zwak</li>
 *     <li>ORC / ARMORED_ORC - snelle bijlvechter en zware vechter met schild</li>
 *     <li>ARMORED_SKELETON - gepantserd skelet met hellebaard</li>
 *     <li>ELITE_ORC / ORC_RIDER - sterke bewakers</li>
 * </ul>
 */
public final class Monster {

    public enum Kind {
        SKELETON, GREATSWORD_SKELETON, SKELETON_ARCHER, BAT, WEREWOLF, WEREBEAR,
        SLIME, ORC, ARMORED_ORC, ARMORED_SKELETON, ELITE_ORC, ORC_RIDER,
        BLOOD_MONSTER, DEMON
    }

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
                    if (player.isPerfectDodge()) {
                        continue;
                    }
                    if (player.isPerfectBlock()) {
                        player.playBlockSound();
                        alive = false;
                        return;
                    }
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
        int coins;
        float footRow = 57f;    // pixelrij (van 100) waarop de voeten staan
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
        skeleton.coins = 2;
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
        greatsword.coins = 4;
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
        archer.coins = 2;
        DEFS[Kind.SKELETON_ARCHER.ordinal()] = archer;

        String b = "sprites/bat/Bat_";
        Def bat = new Def();
        bat.name = "Bat";
        bat.maxHealth = 25;
        bat.speed = 150f;
        bat.attackCooldown = 1.9f;
        bat.flying = true;
        bat.hitHalfWidth = 46f;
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
        bat.coins = 1;
        DEFS[Kind.BAT.ordinal()] = bat;

        String w = "sprites/werewolf/Werewolf_";
        Def wolf = new Def();
        wolf.name = "Werewolf";
        wolf.maxHealth = 180;
        wolf.speed = 140f;
        wolf.size = 210f;
        wolf.attackCooldown = 2.4f;
        wolf.poise = 25;
        wolf.weight = 0.6f;
        wolf.hitHalfWidth = 42f;
        wolf.idle = anim("mWolfIdle", w + "Idle.png", 6, 0.12f, true);
        wolf.walk = anim("mWolfWalk", w + "Walk.png", 8, 0.07f, true);
        wolf.hurt = anim("mWolfHurt", w + "Hurt.png", 4, 0.1f, false);
        wolf.death = anim("mWolfDeath", w + "Death.png", 4, 0.18f, false);
        wolf.attacks = new Attack[]{
                new Attack(anim("mWolfAtk1", w + "Attack01.png", 9, 0.11f, false), 5, 85f, 12,
                        Player.AttackType.NORMAL, 320f),
                new Attack(anim("mWolfAtk2", w + "Attack02.png", 13, 0.11f, false), 8, 110f, 18,
                        Player.AttackType.HEAVY, 420f).lunge(4, 7, 380f)
        };
        wolf.coins = 14;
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
        bear.coins = 16;
        DEFS[Kind.WEREBEAR.ordinal()] = bear;

        String slimePath = "sprites/slime/Slime_";
        Def slime = new Def();
        slime.name = "Slime";
        slime.maxHealth = 35;
        slime.speed = 55f;
        slime.attackCooldown = 1.8f;
        slime.hitHalfWidth = 30f;
        slime.idle = anim("mSlimeIdle", slimePath + "Idle.png", 6, 0.13f, true);
        slime.walk = anim("mSlimeWalk", slimePath + "Walk.png", 6, 0.1f, true);
        slime.hurt = anim("mSlimeHurt", slimePath + "Hurt.png", 4, 0.11f, false);
        slime.death = anim("mSlimeDeath", slimePath + "Death.png", 4, 0.16f, false);
        slime.attacks = new Attack[]{
                new Attack(anim("mSlimeAtk1", slimePath + "Attack01.png", 6, 0.1f, false), 3, 75f, 6,
                        Player.AttackType.NORMAL, 180f),
                new Attack(anim("mSlimeAtk2", slimePath + "Attack02.png", 12, 0.1f, false), 8, 80f, 10,
                        Player.AttackType.NORMAL, 260f)
        };
        slime.coins = 1;
        DEFS[Kind.SLIME.ordinal()] = slime;

        String orcPath = "sprites/orc/Orc_";
        Def orc = new Def();
        orc.name = "Orc";
        orc.maxHealth = 70;
        orc.speed = 95f;
        orc.attackCooldown = 1.5f;
        orc.idle = anim("mOrcIdle", orcPath + "Idle.png", 6, 0.13f, true);
        orc.walk = anim("mOrcWalk", orcPath + "Walk.png", 8, 0.1f, true);
        orc.hurt = anim("mOrcHurt", orcPath + "Hurt.png", 4, 0.11f, false);
        orc.death = anim("mOrcDeath", orcPath + "Death.png", 4, 0.16f, false);
        orc.attacks = new Attack[]{
                new Attack(anim("mOrcAtk1", orcPath + "Attack01.png", 6, 0.1f, false), 3, 78f, 9,
                        Player.AttackType.NORMAL, 280f),
                new Attack(anim("mOrcAtk2", orcPath + "Attack02.png", 6, 0.1f, false), 3, 80f, 11,
                        Player.AttackType.NORMAL, 300f)
        };
        orc.coins = 2;
        DEFS[Kind.ORC.ordinal()] = orc;

        String armoredOrcPath = "sprites/armored-orc/Armored_Orc_";
        Def armoredOrc = new Def();
        armoredOrc.name = "Armored Orc";
        armoredOrc.maxHealth = 120;
        armoredOrc.speed = 65f;
        armoredOrc.attackCooldown = 1.9f;
        armoredOrc.poise = 20;
        armoredOrc.weight = 0.6f;
        armoredOrc.hitHalfWidth = 42f;
        armoredOrc.canBlock = true;
        armoredOrc.idle = anim("mArmoredOrcIdle", armoredOrcPath + "Idle.png", 6, 0.13f, true);
        armoredOrc.walk = anim("mArmoredOrcWalk", armoredOrcPath + "Walk.png", 8, 0.1f, true);
        armoredOrc.hurt = anim("mArmoredOrcHurt", armoredOrcPath + "Hurt.png", 4, 0.11f, false);
        armoredOrc.death = anim("mArmoredOrcDeath", armoredOrcPath + "Death.png", 4, 0.16f, false);
        armoredOrc.block = anim("mArmoredOrcBlock", armoredOrcPath + "Block.png", 4, 0.08f, false);
        armoredOrc.attacks = new Attack[]{
                new Attack(anim("mArmoredOrcAtk1", armoredOrcPath + "Attack01.png", 7, 0.1f, false), 4, 80f, 12,
                        Player.AttackType.NORMAL, 340f),
                new Attack(anim("mArmoredOrcAtk2", armoredOrcPath + "Attack02.png", 8, 0.1f, false), 5, 95f, 13,
                        Player.AttackType.NORMAL, 360f),
                new Attack(anim("mArmoredOrcAtk3", armoredOrcPath + "Attack03.png", 9, 0.1f, false), 5, 90f, 15,
                        Player.AttackType.ABILITY, 400f).bothSides()
        };
        armoredOrc.coins = 4;
        DEFS[Kind.ARMORED_ORC.ordinal()] = armoredOrc;

        String armoredSkeletonPath = "sprites/armored-skeleton/Armored_Skeleton_";
        Def armoredSkeleton = new Def();
        armoredSkeleton.name = "Armored Skeleton";
        armoredSkeleton.maxHealth = 90;
        armoredSkeleton.speed = 70f;
        armoredSkeleton.attackCooldown = 1.7f;
        armoredSkeleton.poise = 15;
        armoredSkeleton.weight = 0.7f;
        armoredSkeleton.idle = anim("mArmoredSkeletonIdle", armoredSkeletonPath + "Idle.png", 6, 0.13f, true);
        armoredSkeleton.walk = anim("mArmoredSkeletonWalk", armoredSkeletonPath + "Walk.png", 8, 0.1f, true);
        armoredSkeleton.hurt = anim("mArmoredSkeletonHurt", armoredSkeletonPath + "Hurt.png", 4, 0.11f, false);
        armoredSkeleton.death = anim("mArmoredSkeletonDeath", armoredSkeletonPath + "Death.png", 4, 0.16f, false);
        armoredSkeleton.attacks = new Attack[]{
                new Attack(anim("mArmoredSkeletonAtk1", armoredSkeletonPath + "Attack01.png", 8, 0.1f, false), 4, 90f, 10,
                        Player.AttackType.NORMAL, 320f),
                new Attack(anim("mArmoredSkeletonAtk2", armoredSkeletonPath + "Attack02.png", 9, 0.1f, false), 3, 75f, 13,
                        Player.AttackType.HEAVY, 380f).bothSides()
        };
        armoredSkeleton.coins = 3;
        DEFS[Kind.ARMORED_SKELETON.ordinal()] = armoredSkeleton;

        String eliteOrcPath = "sprites/elite-orc/Elite_Orc_";
        Def eliteOrc = new Def();
        eliteOrc.name = "Elite Orc";
        eliteOrc.maxHealth = 260;
        eliteOrc.speed = 90f;
        eliteOrc.size = 220f;
        eliteOrc.attackCooldown = 1.7f;
        eliteOrc.poise = 30;
        eliteOrc.weight = 0.4f;
        eliteOrc.hitHalfWidth = 48f;
        eliteOrc.idle = anim("mEliteOrcIdle", eliteOrcPath + "Idle.png", 6, 0.13f, true);
        eliteOrc.walk = anim("mEliteOrcWalk", eliteOrcPath + "Walk.png", 8, 0.1f, true);
        eliteOrc.hurt = anim("mEliteOrcHurt", eliteOrcPath + "Hurt.png", 4, 0.11f, false);
        eliteOrc.death = anim("mEliteOrcDeath", eliteOrcPath + "Death.png", 4, 0.16f, false);
        eliteOrc.attacks = new Attack[]{
                new Attack(anim("mEliteOrcAtk1", eliteOrcPath + "Attack01.png", 7, 0.1f, false), 3, 95f, 15,
                        Player.AttackType.NORMAL, 380f),
                new Attack(anim("mEliteOrcAtk2", eliteOrcPath + "Attack02.png", 11, 0.1f, false), 2, 105f, 17,
                        Player.AttackType.ABILITY, 400f).bothSides(),
                new Attack(anim("mEliteOrcAtk3", eliteOrcPath + "Attack03.png", 9, 0.1f, false), 4, 115f, 22,
                        Player.AttackType.HEAVY, 460f)
        };
        eliteOrc.coins = 18;
        DEFS[Kind.ELITE_ORC.ordinal()] = eliteOrc;

        String riderPath = "sprites/orc-rider/Orc_Rider_";
        Def rider = new Def();
        rider.name = "Orc Rider";
        rider.maxHealth = 220;
        rider.speed = 145f;
        rider.size = 220f;
        rider.attackCooldown = 1.5f;
        rider.poise = 25;
        rider.weight = 0.5f;
        rider.hitHalfWidth = 50f;
        rider.canBlock = true;
        rider.idle = anim("mOrcRiderIdle", riderPath + "Idle.png", 6, 0.13f, true);
        rider.walk = anim("mOrcRiderWalk", riderPath + "Walk.png", 8, 0.1f, true);
        rider.hurt = anim("mOrcRiderHurt", riderPath + "Hurt.png", 4, 0.11f, false);
        rider.death = anim("mOrcRiderDeath", riderPath + "Death.png", 4, 0.16f, false);
        rider.block = anim("mOrcRiderBlock", riderPath + "Block.png", 4, 0.08f, false);
        rider.attacks = new Attack[]{
                new Attack(anim("mOrcRiderAtk1", riderPath + "Attack01.png", 8, 0.1f, false), 4, 95f, 12,
                        Player.AttackType.NORMAL, 340f).lunge(3, 5, 300f),
                new Attack(anim("mOrcRiderAtk2", riderPath + "Attack02.png", 9, 0.1f, false), 5, 110f, 18,
                        Player.AttackType.HEAVY, 440f),
                new Attack(anim("mOrcRiderAtk3", riderPath + "Attack03.png", 11, 0.1f, false), 6, 105f, 15,
                        Player.AttackType.ABILITY, 380f).bothSides()
        };
        rider.coins = 16;
        DEFS[Kind.ORC_RIDER.ordinal()] = rider;

        String bloodPath = "sprites/blood_monster/Blood Monster_A_";
        Def blood = new Def();
        blood.name = "Blood Monster";
        blood.maxHealth = 90;
        blood.speed = 80f;
        blood.attackCooldown = 1.7f;
        blood.poise = 15;
        blood.weight = 0.7f;
        blood.hitHalfWidth = 40f;
        blood.idle = anim("mBloodIdle", bloodPath + "Idle.png", 6, 0.13f, true);
        blood.walk = anim("mBloodWalk", bloodPath + "Walk.png", 8, 0.1f, true);
        blood.hurt = anim("mBloodHurt", bloodPath + "Hurt.png", 4, 0.11f, false);
        blood.death = anim("mBloodDeath", bloodPath + "Death.png", 4, 0.16f, false);
        blood.attacks = new Attack[]{
                new Attack(anim("mBloodAtk1", bloodPath + "Attack01.png", 8, 0.09f, false), 4, 85f, 11,
                        Player.AttackType.NORMAL, 300f),
                new Attack(anim("mBloodAtk2", bloodPath + "Attack02.png", 8, 0.1f, false), 5, 95f, 14,
                        Player.AttackType.ABILITY, 340f)
        };
        blood.coins = 3;
        DEFS[Kind.BLOOD_MONSTER.ordinal()] = blood;

        String demonPath = "sprites/demon/Demon_A_";
        Def demon = new Def();
        demon.name = "Demon";
        demon.maxHealth = 320;
        demon.speed = 105f;
        demon.size = 270f;
        demon.attackCooldown = 1.6f;
        demon.poise = 30;
        demon.weight = 0.4f;
        demon.hitHalfWidth = 46f;
        demon.idle = anim("mDemonIdle", demonPath + "Idle.png", 6, 0.13f, true);
        demon.walk = anim("mDemonWalk", demonPath + "Walk.png", 8, 0.09f, true);
        demon.hurt = anim("mDemonHurt", demonPath + "Hurt.png", 4, 0.11f, false);
        demon.death = anim("mDemonDeath", demonPath + "Death.png", 4, 0.2f, false);
        demon.attacks = new Attack[]{
                new Attack(anim("mDemonAtk1", demonPath + "Attack01.png", 7, 0.1f, false), 4, 100f, 16,
                        Player.AttackType.NORMAL, 380f),
                new Attack(anim("mDemonAtk2", demonPath + "Attack02.png", 7, 0.11f, false), 3, 105f, 22,
                        Player.AttackType.HEAVY, 440f)
        };
        demon.coins = 22;
        DEFS[Kind.DEMON.ordinal()] = demon;
    }

    /** Druk op de spelers: alle vijanden lopen sneller en vallen vaker aan. */
    private static final float SPEED_PRESSURE = 1.15f;
    private static final float COOLDOWN_PRESSURE = 0.75f;
    /** Een bewaker onder de helft van zijn leven. */
    private static final float ENRAGED_SPEED = 1.35f;
    private static final float ENRAGED_COOLDOWN = 0.65f;
    /** Elke klap duwt een bewaker minstens zo hard terug, ook als hij woedend is. */
    private static final float BOSS_KNOCKBACK = 260f;
    private static final float BOSS_SIZE = 2f;          // bewakers zijn dubbel zo groot
    private static final float BOSS_REACH = 1.6f;       // hun wapens reiken dus ook verder
    private static final float BOSS_WIDTH = 1.8f;
    private static final float WARNING_TIME = 0.28f;    // zo lang voor de klap verschijnt de waarschuwing
    private static final float PARRY_STUN = 1.3f;
    private static final float BOSS_PARRY_STUN = 0.8f;
    private static final float DODGE_STUN = 0.6f;
    private static final float EXPOSED_TIME = 1.8f;
    private static final float SPECIAL_WINDUP = 0.9f;
    private static final float SPECIAL_PAUSE = 7f;
    private static final float ENRAGED_SPECIAL_PAUSE = 4.5f;
    private static final float SHOCKWAVE_SPEED = 430f;
    private static final float SHOCKWAVE_RANGE = 650f;
    private static final float SHOCKWAVE_HEIGHT = 40f;     // hoger dan dit = eroverheen gesprongen
    private static final int SHOCKWAVE_DAMAGE = 18;
    private static final float SLAM_STUCK_TIME = 1.6f;
    private static final float CHARGE_SPEED = 620f;
    private static final float CHARGE_HEIGHT = 60f;
    private static final float CHARGE_OVERSHOOT = 140f;
    private static final int CHARGE_DAMAGE = 22;
    private static final float CRASH_STUN_TIME = 2f;
    private static final int FIRE_VOLLEYS = 3;
    private static final float FIRE_GAP = 1.1f;
    private static final float FIRE_CAST_TIME = 3.6f;
    private static final float FIRE_HALF_WIDTH = 42f;
    private static final int FIRE_DAMAGE = 16;

    static {
        for (Def def : DEFS) {
            def.speed *= SPEED_PRESSURE;
            def.attackCooldown *= COOLDOWN_PRESSURE;
        }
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
    private static final float BAT_HOVER_HEIGHT = 55f;   // binnen bereik van zwaard en pijl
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
    private boolean enraged;
    private boolean minion;         // opgeroepen hulp van een bewaker
    private boolean looted;
    private boolean sealed;         // bewaker wacht: onkwetsbaar tot zijn arena dicht is
    private float exposedTime;      // na een perfecte block/dodge: dubbele schade
    private boolean networkCopy;    // kopie van de host: alleen tekenen
    private boolean networkEngaged;
    private boolean networkStrike;
    private Player defender;
    private boolean dodged;

    // ---- speciale aanval van een bewaker: werebear slaat op de grond, orc rider stormt ----
    private enum Special { NONE, WINDUP, CHARGE, RECOVER }

    /** Een schokgolf over de grond: spring eroverheen of ga op een platform staan. */
    public static final class Shockwave {
        private float x;
        private final float direction;
        private float travelled;
        private final List<Player> hit = new ArrayList<>();

        private Shockwave(float x, float direction) {
            this.x = x;
            this.direction = direction;
        }

        public float getX() {
            return x;
        }
    }

    /** Vuurzuil onder de voeten: eerst een rode plek op de grond, dan schiet het vuur omhoog. */
    public static final class Flame {
        public static final float EMBERS = 1.0f;     // eerst alleen pixels op de grond
        public static final float WARNING = 1.5f;    // daarna kleine vlammen, dan pas de zuil
        public static final float RISE = 0.35f;      // zo lang duurt het omhoogschieten
        public static final float BURNING = 1.0f;
        public static final float HEIGHT = 200f;    // een laag platform is niet hoog genoeg
        private final float x;
        private float age;
        private final List<Player> hit = new ArrayList<>();

        private Flame(float x) {
            this.x = x;
        }

        public float getX() {
            return x;
        }

        public float getAge() {
            return age;
        }
    }

    private final List<Flame> flames = new ArrayList<>();
    private int volleys;
    private Special special = Special.NONE;
    private float specialTime;
    private float specialCooldown = 3f;
    private float chargeDirection;
    private float chargeEnd;        // waar de stormloop stopt: net voorbij de speler
    private final List<Player> chargeHit = new ArrayList<>();
    private final List<Shockwave> shockwaves = new ArrayList<>();
    private boolean crashed;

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

    /** Hulp die een woedende bewaker oproept: blijft in het gebied en gaat meteen aanvallen. */
    public static Monster minion(Kind kind, float x, float groundY, float areaLeft, float areaRight) {
        Monster monster = new Monster(kind, x, groundY, true, areaLeft, areaRight);
        monster.minion = true;
        return monster;
    }

    /** @return true precies één keer: als een bewaker onder de helft van zijn leven komt */
    public boolean consumeEnrage() {
        if (!isBoss() || enraged || health <= 0 || health > def.maxHealth / 2) {
            return false;
        }
        enraged = true;
        roar();
        Sfx.ENRAGE.play();
        provokedTime = 600f;
        attackCooldown = 0f;
        return true;
    }

    /** @return de munten die vrijkomen: eenmalig, zodra de vijand dood is */
    public int consumeLoot() {
        if (health > 0 || looted) {
            return 0;
        }
        looted = true;
        return minion ? 1 : def.coins;
    }

    /** De klap komt bijna: nu blocken of dashen. */
    public boolean isAboutToStrike() {
        if (networkCopy) {
            return networkStrike && health > 0;
        }
        if (health <= 0 || def.ranged || attack == null || attackHit) {
            return false;
        }
        float left = attack.hitFrame * attack.anim.frameTime - animationTime;
        return left <= WARNING_TIME;
    }

    /** @return de speler die net perfect verdedigde (eenmalig), anders null */
    public Player consumeDefender() {
        Player result = defender;
        defender = null;
        return result;
    }

    public boolean wasDodged() {
        return dodged;
    }

    public void seal() {
        sealed = true;
    }

    public void unseal() {
        sealed = false;
    }

    /** Elke bewaker heeft zijn eigen stem. */
    public void roar() {
        Sfx voice = switch (kind) {
            case WEREWOLF -> Sfx.ROAR_WOLF;
            case WEREBEAR -> Sfx.ROAR_BEAR;
            case ORC_RIDER -> Sfx.ROAR_RIDER;
            case DEMON -> Sfx.ROAR_DEMON;
            default -> Sfx.ROAR_ORC;
        };
        voice.play();
    }

    public boolean isBoss() {
        return stationed && !minion;
    }

    public float getGroundY() {
        return groundY;
    }

    public float getAreaLeft() {
        return homeLeft;
    }

    public float getAreaRight() {
        return homeRight;
    }

    private float speed() {
        return def.speed * (enraged ? ENRAGED_SPEED : 1f);
    }

    public void update(float delta, Player[] players, List<Projectile> projectiles) {
        spawnTime += delta;
        hurtFlash = Math.max(0f, hurtFlash - delta);
        exposedTime = Math.max(0f, exposedTime - delta);
        bobTime += delta;

        updateShockwaves(delta, players);
        updateFlames(delta, players);

        if (health <= 0) {
            special = Special.NONE;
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

        if (special != Special.NONE) {
            updateSpecial(delta, players);
            return;
        }
        specialCooldown = Math.max(0f, specialCooldown - delta);
        if (hasSpecial() && specialCooldown <= 0f && attack == null && stunTimeLeft <= 0f && startSpecial(players)) {
            return;
        }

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
            if (stationed) {   // boven zijn eigen plateau blijven, niet de grond in
                x = clampToLeash(x);
                y = Math.max(y, groundY + 20f);
            }
        } else if (def.ranged) {
            updateArcher(delta, players, projectiles);
        } else {
            updateMelee(delta, players);
        }
    }

    // ---- speciale aanvallen ----

    private boolean hasSpecial() {
        return isBoss() && (kind == Kind.WEREBEAR || kind == Kind.ORC_RIDER || kind == Kind.DEMON);
    }

    /** Begint alleen als er iemand in of vlak bij het gebied is (ook op een platform). */
    private boolean startSpecial(Player[] players) {
        if (sealed) {
            return false;
        }
        for (Player player : players) {
            if (player.getHealth() > 0 && player.getX() > homeLeft - 150f && player.getX() < homeRight + 150f) {
                special = Special.WINDUP;
                specialTime = 0f;
                blockTimeLeft = 0f;
                if (kind == Kind.ORC_RIDER) {
                    aimCharge(players);
                    setAnimation(def.idle);
                } else if (kind == Kind.DEMON) {
                    volleys = 0;
                    setAnimation(def.attacks[1].anim);
                } else {
                    setAnimation(def.attacks[2].anim);
                }
                return true;
            }
        }
        return false;
    }

    /** Richt de stormloop op de dichtstbijzijnde levende speler, tot net voorbij die speler. */
    private void aimCharge(Player[] players) {
        Player target = null;
        for (Player player : players) {
            if (player.getHealth() > 0 && player.getX() > homeLeft - 150f && player.getX() < homeRight + 150f
                    && (target == null || Math.abs(player.getX() - x) < Math.abs(target.getX() - x))) {
                target = player;
            }
        }
        if (target == null) {
            return;     // niemand meer: houd de laatste richting aan
        }
        chargeDirection = target.getX() < x ? -1f : 1f;
        facingLeft = chargeDirection < 0f;
        chargeEnd = MathUtils.clamp(target.getX() + chargeDirection * CHARGE_OVERSHOOT,
                homeLeft - NORMAL_LEASH, homeRight + NORMAL_LEASH);
    }

    private void updateSpecial(float delta, Player[] players) {
        specialTime += delta;
        if (special == Special.WINDUP && kind == Kind.DEMON) {
            castFire(players);
            return;
        }
        if (special == Special.WINDUP) {
            if (kind == Kind.WEREBEAR) {
                // langzaam uithalen: de klap valt aan het eind van de opbouw
                Attack slam = def.attacks[2];
                frame = Math.min(slam.hitFrame - 1, (int) (specialTime / SPECIAL_WINDUP * slam.hitFrame));
            } else {
                aimCharge(players);     // blijft de speler volgen tot hij vertrekt
                advanceAnimation(delta);
            }
            if (specialTime >= SPECIAL_WINDUP) {
                specialTime = 0f;
                if (kind == Kind.WEREBEAR) {
                    Sfx.SLAM.play();
                    shockwaves.add(new Shockwave(x, -1f));
                    shockwaves.add(new Shockwave(x, 1f));
                    frame = def.attacks[2].hitFrame;
                    special = Special.RECOVER;
                    exposedTime = SLAM_STUCK_TIME;      // poten zitten vast: dubbele schade
                } else {
                    chargeHit.clear();
                    special = Special.CHARGE;
                    Sfx.CHARGE.play();
                    setAnimation(def.walk);
                }
            }
            return;
        }
        if (special == Special.CHARGE) {
            advanceAnimation(delta * 2f);
            x += chargeDirection * CHARGE_SPEED * delta;
            for (Player player : players) {
                if (player.getHealth() > 0 && !chargeHit.contains(player) && Math.abs(player.getX() - x) < 60f
                        && player.getFeetY() - groundY < CHARGE_HEIGHT && !player.isPerfectDodge()) {
                    chargeHit.add(player);
                    player.takeDamage(CHARGE_DAMAGE, Player.AttackType.ABILITY, chargeDirection);
                    player.applyKnockback(chargeDirection, 420f, 0.35f);
                }
            }
            if ((chargeEnd - x) * chargeDirection <= 0f) {
                x = chargeEnd;
                crashed = true;
                endSpecial();
                exposedTime = CRASH_STUN_TIME;
                stun(CRASH_STUN_TIME);
                setAnimation(def.idle);
            }
            return;
        }
        // RECOVER: vast na de grondslag
        if (specialTime >= SLAM_STUCK_TIME) {
            endSpecial();
            setAnimation(def.idle);
        }
    }

    /** De demon houdt zijn wapen omhoog en zet een paar keer vuur onder elke speler. */
    private void castFire(Player[] players) {
        frame = 1;
        if (volleys < FIRE_VOLLEYS && specialTime >= volleys * FIRE_GAP) {
            volleys++;
            for (Player player : players) {
                if (player.getHealth() > 0 && player.getX() > homeLeft - 150f && player.getX() < homeRight + 150f) {
                    flames.add(new Flame(player.getX()));
                    if (enraged) {      // ook ernaast, dus verder wegrennen
                        flames.add(new Flame(player.getX() + (player.getX() < x ? -130f : 130f)));
                    }
                }
            }
        }
        if (specialTime >= FIRE_CAST_TIME) {
            specialTime = 0f;
            special = Special.RECOVER;
            frame = def.attacks[1].hitFrame;
            exposedTime = SLAM_STUCK_TIME;      // uitgeput: dubbele schade
        }
    }

    private void updateFlames(float delta, Player[] players) {
        if (health <= 0) {
            flames.clear();
            return;
        }
        Iterator<Flame> iterator = flames.iterator();
        while (iterator.hasNext()) {
            Flame flame = iterator.next();
            boolean warning = flame.age < Flame.WARNING;
            flame.age += delta;
            if (flame.age < Flame.WARNING) {
                continue;
            }
            if (warning) {
                Sfx.FIRE.play();
            }
            if (flame.age < Flame.WARNING + Flame.RISE / 2f) {
                continue;
            }
            for (Player player : players) {
                if (player.getHealth() > 0 && !flame.hit.contains(player)
                        && Math.abs(player.getX() - flame.x) < FIRE_HALF_WIDTH
                        && player.getFeetY() - groundY < Flame.HEIGHT && !player.isPerfectDodge()) {
                    flame.hit.add(player);
                    player.takeDamage(FIRE_DAMAGE, Player.AttackType.ABILITY, player.getX() < flame.x ? -1f : 1f);
                }
            }
            if (flame.age > Flame.WARNING + Flame.BURNING) {
                iterator.remove();
            }
        }
    }

    public List<Flame> getFlames() {
        return flames;
    }

    private void endSpecial() {
        special = Special.NONE;
        specialCooldown = enraged ? ENRAGED_SPECIAL_PAUSE : SPECIAL_PAUSE;
    }

    private void updateShockwaves(float delta, Player[] players) {
        Iterator<Shockwave> iterator = shockwaves.iterator();
        while (iterator.hasNext()) {
            Shockwave wave = iterator.next();
            wave.x += wave.direction * SHOCKWAVE_SPEED * delta;
            wave.travelled += SHOCKWAVE_SPEED * delta;
            for (Player player : players) {
                if (player.getHealth() > 0 && !wave.hit.contains(player) && Math.abs(player.getX() - wave.x) < 24f
                        && player.getFeetY() - groundY < SHOCKWAVE_HEIGHT && !player.isPerfectDodge()) {
                    wave.hit.add(player);
                    player.takeDamage(SHOCKWAVE_DAMAGE, Player.AttackType.ABILITY, wave.direction);
                    player.applyKnockback(wave.direction, 260f, 0.25f);
                }
            }
            // de golf blijft op het plateau van de bewaker
            if (wave.travelled > SHOCKWAVE_RANGE || wave.x < homeLeft - 180f || wave.x > homeRight + 180f) {
                iterator.remove();
            }
        }
    }

    public List<Shockwave> getShockwaves() {
        return shockwaves;
    }

    /** Waarschuwing tijdens de opbouw: wat moet de speler doen? Anders null. */
    public String getSpecialWarning() {
        if (special != Special.WINDUP || health <= 0) {
            return null;
        }
        if (kind == Kind.DEMON) {
            return "KEEP MOVING!";
        }
        return kind == Kind.WEREBEAR ? "JUMP!" : "GET UP HIGH!";
    }

    /** @return true precies één keer na een botsing aan het eind van een stormloop */
    public boolean consumeCrash() {
        boolean result = crashed;
        crashed = false;
        return result;
    }

    // ---- lopende vechters (skeleton, greatsword, werewolf, werebear) ----

    private void updateMelee(float delta, Player[] players) {
        if (attack != null) {
            updateAttack(delta, players);
            return;
        }
        Player target = findTarget(players);
        if (target == null) {
            prowl(delta, players);
            advanceAnimation(delta);
            return;
        }

        float distance = target.getX() - x;
        facingLeft = distance < 0f;
        Attack planned = def.attacks[nextAttack];
        float range = planned.range * reachScale();
        if (Math.abs(distance) <= range * 0.9f && attackCooldown <= 0f) {
            startAttack(planned);
            updateAttack(delta, players);
            return;
        }
        if (Math.abs(distance) > range * 0.7f) {
            float before = x;
            x += Math.signum(distance) * speed() * delta;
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
        x += Math.signum(distance) * speed() * 0.45f * delta;
        setAnimation(def.walk);
    }

    /**
     * Niemand bereikbaar (spelers op een platform of hoger/lager): onrustig heen en weer lopen onder
     * de dichtstbijzijnde speler. Een bewaker doet dat alleen voor spelers in zijn gebied.
     */
    private void prowl(float delta, Player[] players) {
        Player below = null;
        for (Player player : players) {
            boolean inReach = !stationed || (player.getX() >= homeLeft - 80f && player.getX() <= homeRight + 80f);
            if (player.getHealth() > 0 && inReach
                    && (below == null || Math.abs(player.getX() - x) < Math.abs(below.getX() - x))) {
                below = player;
            }
        }
        if (below == null) {
            if (stationed) {
                patrol(delta);
            } else {
                setAnimation(def.idle);
            }
            return;
        }
        if (patrolPause > 0f) {
            patrolPause -= delta;
            setAnimation(def.idle);
            return;
        }
        // doel niet te ver van de speler houden (die kan intussen verplaatst zijn)
        float distance = patrolTarget - x;
        if (Math.abs(distance) < 8f || Math.abs(patrolTarget - below.getX()) > 180f) {
            float side = x < below.getX() ? 1f : -1f;            // naar de andere kant
            patrolTarget = below.getX() + side * MathUtils.random(50f, 160f);
            patrolPause = MathUtils.random(0.1f, 0.5f);
            setAnimation(def.idle);
            return;
        }
        facingLeft = distance < 0f;
        float before = x;
        x = clampToLeash(x + Math.signum(distance) * speed() * 0.7f * delta);
        if (x == before) {
            patrolTarget = x;       // tegen de rand van het gebied: nieuw doel
        }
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
            prowl(delta, players);
            advanceAnimation(delta);
            return;
        }
        float distance = target.getX() - x;
        float abs = Math.abs(distance);
        if (abs < 230f && attackCooldown > 0.6f) {
            // te dichtbij: achteruit lopen
            facingLeft = distance > 0f;
            x -= Math.signum(distance) * speed() * 0.85f * delta;
            setAnimation(def.walk);
        } else if (abs > 560f) {
            facingLeft = distance < 0f;
            x += Math.signum(distance) * speed() * delta;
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
                float maxStepX = speed() * 2.2f * delta;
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
            hoverX = target.getX() + hoverSide * 70f;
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
        x += MathUtils.clamp(dx, -speed() * delta, speed() * delta);
        y += MathUtils.clamp(dy, -speed() * delta, speed() * delta);
        setAnimation(def.idle);
        advanceAnimation(delta);
    }

    // ---- gedeelde aanval-logica ----

    private void startAttack(Attack chosen) {
        attack = chosen;
        if (isBoss()) {
            Sfx.BOSS_ATTACK.play();
        }
        setAnimation(chosen.anim);
        attackHit = false;
        attackCooldown = def.attackCooldown * MathUtils.random(0.85f, 1.25f) * (enraged ? ENRAGED_COOLDOWN : 1f);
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
            Player perfect = null;
            boolean byDodge = false;
            for (Player player : players) {
                if (player.isPerfectDodge() && (canHit(player, player.getX()) || canHit(player, player.getDashStartX()))) {
                    perfect = player;
                    byDodge = true;
                } else if (canHit(player, player.getX())) {
                    if (player.isPerfectBlock()) {
                        player.playBlockSound();
                        perfect = player;
                        byDodge = false;
                        continue;
                    }
                    boolean wasBlocking = player.isBlocking();
                    float direction = player.getX() < x ? -1f : 1f;
                    player.takeDamage(attack.damage, attack.type, direction);
                    if (player.getHealth() > 0 && !wasBlocking && attack.knockback > 0f) {
                        player.applyKnockback(direction, attack.knockback, 0.3f);
                    }
                }
            }
            if (perfect != null) {
                defender = perfect;
                dodged = byDodge;
                exposedTime = EXPOSED_TIME;
                blockTimeLeft = 0f;
                stun(byDodge ? DODGE_STUN : (isBoss() ? BOSS_PARRY_STUN : PARRY_STUN));
                setAnimation(def.hurt);
                return;
            }
        }
        if (animationTime >= attack.anim.duration()) {
            attack = null;
            setAnimation(def.idle);
        }
    }

    private boolean canHit(Player player, float playerX) {
        if (player.getHealth() <= 0) {
            return false;
        }
        float distance = playerX - x;
        if (def.flying) {
            return Math.abs(distance) <= attack.range
                    && Math.abs(player.getFeetY() + 22f - y) <= 55f;
        }
        if (Math.abs(player.getFeetY() - groundY) > GROUND_VERTICAL_RANGE) {
            return false;
        }
        boolean inFront = attack.bothSides || (facingLeft ? distance <= 15f : distance >= -15f);
        return inFront && Math.abs(distance) <= attack.range * reachScale();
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
        if (damage <= 0 || health <= 0 || sealed) {
            return 0;
        }
        if (exposedTime > 0f) {
            damage *= 2;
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
        Sfx sound = health > 0 ? (isBoss() ? Sfx.BOSS_HIT : Sfx.ENEMY_HIT)
                : (isBoss() ? Sfx.BOSS_DEATH : Sfx.ENEMY_DEATH);
        sound.play();
        if (health > 0 && special != Special.NONE) {
            return damage;      // een speciale aanval laat zich niet onderbreken of wegduwen
        }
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
        if (isBoss()) {
            applyKnockback(direction, Math.max(BOSS_KNOCKBACK, 300f * def.weight), 0.22f);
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
        if (!def.canBlock || health <= 0 || special != Special.NONE || attack != null || blockTimeLeft > 0f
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
        if (health <= 0 || duration <= 0f || special != Special.NONE) {
            return;
        }
        attack = null;
        stunTimeLeft = duration;
        stunDuration = duration;
    }

    /** Twee vijanden niet precies op elkaar laten staan. */
    public void separateFrom(Monster other) {
        if (special == Special.CHARGE || other.special == Special.CHARGE) {
            return;     // een stormloop gaat dwars door de eigen troepen heen
        }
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
        boolean angry = enraged && health > 0;
        boolean tinted = alpha < 1f || hurtFlash > 0f || angry;
        if (tinted) {
            float gb = hurtFlash > 0f ? 0.45f : (angry ? 0.6f : 1f);
            GameApp.getSpriteBatch().setColor(1f, gb, gb, alpha);
        }
        GameApp.drawSpritesheetFrameCentered(animation.key, 0, frame, x, getSpriteY(),
                size(), size(), 0f, facingLeft, false);
        if (tinted) {
            GameApp.getSpriteBatch().setColor(1f, 1f, 1f, 1f);
        }
        if (isStunned()) {
            int starsFrame = (int) ((stunDuration - stunTimeLeft) / 0.07f) % 8;
            GameApp.drawSpritesheetFrameCentered("stunStars", 0, starsFrame,
                    x, getSpriteY() + 45f * (size() / def.size), 200f, 200f, 0f, false, false);
        }
    }

    // ---------------- multiplayer: de host stuurt de vijanden naar de andere speler ----------------

    public void writeNetworkState(StringBuilder sb) {
        Anim[] anims = networkAnims();
        int index = 0;
        for (int i = 0; i < anims.length; i++) {
            if (anims[i] == animation) {
                index = i;
            }
        }
        sb.append(x).append(' ').append(health).append(' ').append(index).append(' ')
                .append(animationTime).append(' ').append(facingLeft ? 1 : 0).append(' ')
                .append(stunTimeLeft).append(' ').append(stunDuration).append(' ').append(corpseTime);
    }

    /** Leest 8 waarden vanaf parts[i]; geeft de index erna terug. */
    public int applyNetworkState(String[] parts, int i) {
        x = Float.parseFloat(parts[i++]);
        health = Integer.parseInt(parts[i++]);
        animation = networkAnims()[Integer.parseInt(parts[i++])];
        animationTime = Float.parseFloat(parts[i++]);
        facingLeft = parts[i++].equals("1");
        stunTimeLeft = Float.parseFloat(parts[i++]);
        stunDuration = Float.parseFloat(parts[i++]);
        corpseTime = Float.parseFloat(parts[i++]);
        spawnTime = SPAWN_FADE_TIME;    // hier loopt update() niet, dus niet vanuit het niets invagen
        int passed = (int) (animationTime / animation.frameTime);
        frame = animation.loops ? passed % animation.frames : Math.min(passed, animation.frames - 1);
        return i;
    }

    // ---------------- multiplayer in de dungeon: alles wat de andere spelers moeten zien ----------------

    /** Projectiel alleen om te tekenen (bij de andere spelers; raakt niemand). */
    public static Projectile visualProjectile(float x, float y, float velocityX) {
        return new Projectile(x, y, velocityX, 0);
    }

    /** Hoe deze vijand gemaakt is: 0 = gewone vijand, 1 = bewaker, 2 = opgeroepen hulp. */
    public int getNetworkRole() {
        return minion ? 2 : (stationed ? 1 : 0);
    }

    /** Maakt een kopie bij een andere speler (alleen om te tekenen, de host rekent hem uit). */
    public static Monster networkCopy(Kind kind, int role, float x, float groundY, float areaLeft, float areaRight) {
        Monster monster = switch (role) {
            case 1 -> new Monster(kind, x, groundY, true, areaLeft, areaRight);
            case 2 -> minion(kind, x, groundY, areaLeft, areaRight);
            default -> new Monster(kind, x, groundY);
        };
        monster.networkCopy = true;
        return monster;
    }

    /** Volledige toestand voor de dungeon: de 8 waarden van writeNetworkState plus effecten. */
    public void writeDungeonNetworkState(StringBuilder sb) {
        writeNetworkState(sb);
        sb.append(' ').append(y).append(' ').append(groundY)
                .append(' ').append(enraged ? 1 : 0).append(' ').append(sealed ? 1 : 0)
                .append(' ').append(special.ordinal())
                .append(' ').append(isEngaged() ? 1 : 0).append(' ').append(isAboutToStrike() ? 1 : 0)
                .append(' ').append(hurtFlash)
                .append(' ').append(flames.size());
        for (Flame flame : flames) {
            sb.append(' ').append(flame.x).append(' ').append(flame.age);
        }
        sb.append(' ').append(shockwaves.size());
        for (Shockwave wave : shockwaves) {
            sb.append(' ').append(wave.x);
        }
    }

    /** Tegenhanger van writeDungeonNetworkState; geeft de index erna terug. */
    public int applyDungeonNetworkState(String[] parts, int i) {
        i = applyNetworkState(parts, i);
        y = Float.parseFloat(parts[i++]);
        groundY = Float.parseFloat(parts[i++]);
        enraged = parts[i++].equals("1");
        sealed = parts[i++].equals("1");
        special = Special.values()[Integer.parseInt(parts[i++])];
        networkEngaged = parts[i++].equals("1");
        networkStrike = parts[i++].equals("1");
        hurtFlash = Float.parseFloat(parts[i++]);
        flames.clear();
        int flameCount = Integer.parseInt(parts[i++]);
        for (int f = 0; f < flameCount; f++) {
            Flame flame = new Flame(Float.parseFloat(parts[i++]));
            flame.age = Float.parseFloat(parts[i++]);
            flames.add(flame);
        }
        shockwaves.clear();
        int waveCount = Integer.parseInt(parts[i++]);
        for (int w = 0; w < waveCount; w++) {
            shockwaves.add(new Shockwave(Float.parseFloat(parts[i++]), 0f));
        }
        return i;
    }

    /** Neemt een kopie over als echte vijand (de host is weg, deze computer rekent nu). */
    public void becomeSimulated() {
        networkCopy = false;
    }

    private Anim[] networkAnims() {
        List<Anim> anims = new ArrayList<>(List.of(def.idle, def.walk, def.hurt, def.death));
        for (Attack option : def.attacks) {
            anims.add(option.anim);
        }
        anims.add(def.block);   // mag null zijn (niet elke vijand kan blocken)
        return anims.toArray(new Anim[0]);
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
        return def.flying ? y - 18f : groundY + size() * (def.footRow - 50f) / 100f;
    }

    /** Waar de levensbalk komt. */
    public float getTopY() {
        return def.flying ? y + 45f : groundY + size() * 0.3f;
    }

    public float getHitHalfWidth() {
        return def.hitHalfWidth * (isBoss() ? BOSS_WIDTH : 1f);
    }

    /** Hoeveel breder dan normaal: zoveel eerder raakt een zwaard hem. */
    public float getExtraWidth() {
        return getHitHalfWidth() - def.hitHalfWidth;
    }

    private float size() {
        return def.size * (isBoss() ? BOSS_SIZE : 1f);
    }

    private float reachScale() {
        return isBoss() ? BOSS_REACH : 1f;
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
        if (networkCopy) {
            return networkEngaged;
        }
        return !stationed || provokedTime > 0f || attack != null || health < def.maxHealth;
    }

    /** Lijk is uitgefaded en mag uit de lijst. */
    public boolean isRemovable() {
        return health <= 0 && corpseTime >= CORPSE_TIME;
    }
}
