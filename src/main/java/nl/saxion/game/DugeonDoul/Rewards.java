package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.game.yourgamename.Player;
import nl.saxion.game.yourgamename.Sfx;
import nl.saxion.game.yourgamename.Terrain;
import nl.saxion.gameapp.GameApp;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Munten, de cijfers per speler en het resultatenscherm na een level. */
final class Rewards {

    /** Munten van alle gehaalde levels in deze run (straks voor de shop). */
    private static int purse;

    static final class Stats {
        int kills;
        int damageDealt;
        int damageTaken;
        int coins;
        int downs;
        int perfects;

        int score() {
            return Math.max(0, kills * 100 + coins * 10 + perfects * 50 + damageDealt - damageTaken);
        }

        int stars() {
            if (downs == 0 && damageTaken <= 60) {
                return 3;
            }
            return downs <= 1 && damageTaken <= 150 ? 2 : 1;
        }
    }

    private static final class Coin {
        float x;
        float y;
        float velocityX;
        float velocityY;
        float age;
    }

    private static final float SIZE = 32f;
    private static final float GRAVITY = 900f;
    private static final float MAGNET_RANGE = 150f;
    private static final float MAGNET_SPEED = 750f;
    private static final float AUTO_COLLECT_AFTER = 5f;

    final Stats[] stats = {new Stats(), new Stats()};
    private final List<Coin> coins = new ArrayList<>();
    private boolean banked;

    static void newRun() {
        purse = 0;
    }

    static void loadAssets() {
        GameApp.addSpriteSheet("coin", "sprites/coin/coin.png", 16, 16);
    }

    static void disposeAssets() {
        GameApp.disposeSpritesheet("coin");
    }

    void reset() {
        stats[0] = new Stats();
        stats[1] = new Stats();
        coins.clear();
        banked = false;
    }

    void burst(float x, float y, int amount) {
        Sfx.COIN_DROP.play();     // een keer per stapeltje, niet per munt
        for (int i = 0; i < amount; i++) {
            Coin coin = new Coin();
            coin.x = x;
            coin.y = y;
            coin.velocityX = MathUtils.random(-130f, 130f);
            coin.velocityY = MathUtils.random(220f, 420f);
            coins.add(coin);
        }
    }

    void update(float delta, Player[] players, Terrain terrain) {
        Iterator<Coin> iterator = coins.iterator();
        while (iterator.hasNext()) {
            Coin coin = iterator.next();
            coin.age += delta;
            int nearest = nearest(coin, players);
            float floor = terrain.groundHeight(coin.x, coin.x) + SIZE / 2f;
            boolean inPit = floor <= DungeonLevelScreen.PIT_HEIGHT * DungeonLevelScreen.TILE + SIZE;
            if (nearest >= 0 && coin.age > 0.5f) {
                float dx = players[nearest].getX() - coin.x;
                float dy = players[nearest].getFeetY() + 20f - coin.y;
                float distance = (float) Math.sqrt(dx * dx + dy * dy);
                if (distance < 30f) {
                    stats[nearest].coins++;
                    Sfx.COIN_PICKUP.play();
                    iterator.remove();
                    continue;
                }
                if (distance < MAGNET_RANGE || coin.age > AUTO_COLLECT_AFTER || (inPit && coin.age > 1.2f)) {
                    float step = Math.min(distance, MAGNET_SPEED * delta);
                    coin.x += dx / distance * step;
                    coin.y += dy / distance * step;
                    continue;
                }
            }
            coin.velocityY -= GRAVITY * delta;
            float nextX = coin.x + coin.velocityX * delta;
            if (terrain.groundHeight(nextX, nextX) > coin.y) {
                coin.velocityX = -coin.velocityX;      // tegen een wand
            } else {
                coin.x = nextX;
            }
            coin.y += coin.velocityY * delta;
            floor = terrain.groundHeight(coin.x, coin.x) + SIZE / 2f;
            if (coin.y < floor) {
                coin.y = floor;
                coin.velocityY = Math.abs(coin.velocityY) * 0.4f;
                coin.velocityX *= 0.6f;
            }
        }
    }

    private static int nearest(Coin coin, Player[] players) {
        int best = -1;
        for (int i = 0; i < players.length; i++) {
            if (players[i].getHealth() > 0
                    && (best < 0 || Math.abs(players[i].getX() - coin.x) < Math.abs(players[best].getX() - coin.x))) {
                best = i;
            }
        }
        return best;
    }

    /** Level gehaald: alles wat nog ligt gaat naar de dichtstbijzijnde speler en in de buidel. */
    void finish(Player[] players) {
        if (banked) {
            return;
        }
        banked = true;
        for (Coin coin : coins) {
            stats[Math.max(0, nearest(coin, players))].coins++;
        }
        coins.clear();
        purse += stats[0].coins + stats[1].coins;
    }

    /** Binnen een sprite batch aanroepen. */
    void drawCoins(float time) {
        for (Coin coin : coins) {
            int frame = (int) ((time + coin.x * 0.003f) / 0.06f) % 14;
            GameApp.drawSpritesheetFrame("coin", 0, frame, coin.x - SIZE / 2f, coin.y - SIZE / 2f, SIZE, SIZE);
        }
    }

    /**
     * @param shown seconden dat het scherm al open is (voor het optellen en de "druk op ENTER")
     */
    void drawResults(float centerX, float worldWidth, float worldHeight, String title, float levelTime,
                     float shown) {
        float count = Math.min(1f, shown / 1.2f);      // cijfers tellen op
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(centerX - worldWidth / 2f, 0f, worldWidth, worldHeight, new Color(0f, 0f, 0f, 0.86f));
        for (int i = 0; i < 2; i++) {
            float x = centerX + (i == 0 ? -430f : 30f);
            GameApp.drawRect(x, 150f, 400f, 390f, "slate-900");
            GameApp.drawRect(x, 534f, 400f, 6f, i == 0 ? "green-500" : "sky-500");
        }
        GameApp.endShapeRendering();
        GameApp.disableTransparency();

        int seconds = (int) levelTime;
        GameApp.startSpriteRendering();
        GameApp.drawTextCentered("lvlBig", title, centerX, 650f, "white");
        GameApp.drawTextCentered("lvlMid", String.format("Time %d:%02d      Purse: %d coins",
                seconds / 60, seconds % 60, purse), centerX, 590f, "amber-200");
        int best = stats[0].score() == stats[1].score() ? -1 : (stats[0].score() > stats[1].score() ? 0 : 1);
        for (int i = 0; i < 2; i++) {
            Stats s = stats[i];
            float x = centerX + (i == 0 ? -230f : 230f);
            GameApp.drawTextCentered("lvlMid", i == 0 ? "KNIGHT" : "ARCHER", x, 500f, "white");
            for (int star = 0; star < 3; star++) {
                boolean earned = star < s.stars() && shown > 0.4f + star * 0.35f;
                int frame = 0;
                GameApp.getSpriteBatch().setColor(earned ? Color.WHITE : new Color(0.25f, 0.25f, 0.3f, 1f));
                GameApp.drawSpritesheetFrame("coin", 0, frame, x - 84f + star * 60f, 430f, 48f, 48f);
                GameApp.getSpriteBatch().setColor(Color.WHITE);
            }
            line(x, 395f, "Kills", Math.round(s.kills * count));
            line(x, 360f, "Damage dealt", Math.round(s.damageDealt * count));
            line(x, 325f, "Damage taken", Math.round(s.damageTaken * count));
            line(x, 290f, "Times down", s.downs);
            line(x, 255f, "Coins", Math.round(s.coins * count));
            line(x, 225f, "Perfect defends", Math.round(s.perfects * count));
            GameApp.drawTextCentered("lvlMid", "Score " + Math.round(s.score() * count), x, 195f, "amber-200");
            if (i == best && count >= 1f) {
                GameApp.drawTextCentered("lvlSmall", "TOP FIGHTER", x, 164f, "amber-400");
            }
        }
        if (shown > 1.2f) {
            GameApp.drawTextCentered("lvlMid", "Press ENTER to continue", centerX, 100f, "white");
        }
        GameApp.endSpriteRendering();
    }

    private static void line(float x, float y, String label, int value) {
        GameApp.drawText("lvlSmall", label, x - 150f, y, "slate-300");
        GameApp.drawText("lvlSmall", String.valueOf(value), x + 110f, y, "white");
    }
}
