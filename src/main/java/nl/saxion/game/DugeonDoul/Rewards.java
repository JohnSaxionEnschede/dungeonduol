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

    /** Cijfers per spelernummer: stats[0] = P1 ... stats[3] = P4. */
    final Stats[] stats = {new Stats(), new Stats(), new Stats(), new Stats()};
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
        for (int i = 0; i < stats.length; i++) {
            stats[i] = new Stats();
        }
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

    void update(float delta, Player[] players, int[] slots, Terrain terrain) {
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
                    stats[slots[nearest] - 1].coins++;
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
    void finish(Player[] players, int[] slots) {
        if (banked) {
            return;
        }
        banked = true;
        for (Coin coin : coins) {
            stats[slots[Math.max(0, nearest(coin, players))] - 1].coins++;
        }
        coins.clear();
        for (Stats s : stats) {
            purse += s.coins;
        }
    }

    // ---------------- multiplayer: de host stuurt munten en cijfers naar de andere spelers ----------------

    void writeNetworkState(StringBuilder sb) {
        sb.append(' ').append(purse).append(' ').append(banked ? 1 : 0);
        for (Stats s : stats) {
            sb.append(' ').append(s.kills).append(' ').append(s.damageDealt).append(' ').append(s.damageTaken)
                    .append(' ').append(s.coins).append(' ').append(s.downs).append(' ').append(s.perfects);
        }
        sb.append(' ').append(coins.size());
        for (Coin coin : coins) {
            sb.append(' ').append(Math.round(coin.x)).append(' ').append(Math.round(coin.y));
        }
    }

    int applyNetworkState(String[] parts, int i) {
        purse = Integer.parseInt(parts[i++]);
        banked = parts[i++].equals("1");
        for (Stats s : stats) {
            s.kills = Integer.parseInt(parts[i++]);
            s.damageDealt = Integer.parseInt(parts[i++]);
            s.damageTaken = Integer.parseInt(parts[i++]);
            s.coins = Integer.parseInt(parts[i++]);
            s.downs = Integer.parseInt(parts[i++]);
            s.perfects = Integer.parseInt(parts[i++]);
        }
        coins.clear();
        int count = Integer.parseInt(parts[i++]);
        for (int c = 0; c < count; c++) {
            Coin coin = new Coin();
            coin.x = Integer.parseInt(parts[i++]);
            coin.y = Integer.parseInt(parts[i++]);
            coin.age = 1f;   // neemt de host het over, dan worden ze meteen opgepakt
            coins.add(coin);
        }
        return i;
    }

    /** Binnen een sprite batch aanroepen. */
    void drawCoins(float time) {
        for (Coin coin : coins) {
            int frame = (int) ((time + coin.x * 0.003f) / 0.06f) % 14;
            GameApp.drawSpritesheetFrame("coin", 0, frame, coin.x - SIZE / 2f, coin.y - SIZE / 2f, SIZE, SIZE);
        }
    }

    /**
     * @param shown   seconden dat het scherm al open is (voor het optellen en de "druk op ENTER")
     * @param slots   spelernummers (1..4) van de spelers, in volgorde
     * @param names   naam boven elk vak (bv. "KNIGHT" of "P3 ARCHER")
     * @param colors  kleur van de streep boven elk vak
     * @param prompt  onderaan, bv. "Press ENTER to continue"
     */
    void drawResults(float centerX, float worldWidth, float worldHeight, String title, float levelTime,
                     float shown, int[] slots, String[] names, String[] colors, String prompt) {
        float count = Math.min(1f, shown / 1.2f);      // cijfers tellen op
        int players = slots.length;
        float boxWidth = players <= 2 ? 400f : 280f;
        float gap = players <= 2 ? 60f : 22f;
        float firstX = centerX - (players * boxWidth + (players - 1) * gap) / 2f;
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(centerX - worldWidth / 2f, 0f, worldWidth, worldHeight, new Color(0f, 0f, 0f, 0.86f));
        for (int i = 0; i < players; i++) {
            float x = firstX + i * (boxWidth + gap);
            GameApp.drawRect(x, 150f, boxWidth, 390f, "slate-900");
            GameApp.drawRect(x, 534f, boxWidth, 6f, colors[i]);
        }
        GameApp.endShapeRendering();
        GameApp.disableTransparency();

        int seconds = (int) levelTime;
        GameApp.startSpriteRendering();
        GameApp.drawTextCentered("lvlBig", title, centerX, 650f, "white");
        GameApp.drawTextCentered("lvlMid", String.format("Time %d:%02d      Purse: %d coins",
                seconds / 60, seconds % 60, purse), centerX, 590f, "amber-200");
        int best = -1;
        boolean tie = false;
        for (int i = 0; i < players; i++) {
            int score = stats[slots[i] - 1].score();
            if (best < 0 || score > stats[slots[best] - 1].score()) {
                best = i;
                tie = false;
            } else if (score == stats[slots[best] - 1].score()) {
                tie = true;
            }
        }
        float half = boxWidth / 2f;
        for (int i = 0; i < players; i++) {
            Stats s = stats[slots[i] - 1];
            float x = firstX + i * (boxWidth + gap) + half;
            GameApp.drawTextCentered("lvlMid", names[i], x, 500f, "white");
            for (int star = 0; star < 3; star++) {
                boolean earned = star < s.stars() && shown > 0.4f + star * 0.35f;
                GameApp.getSpriteBatch().setColor(earned ? Color.WHITE : new Color(0.25f, 0.25f, 0.3f, 1f));
                GameApp.drawSpritesheetFrame("coin", 0, 0, x - 84f + star * 60f, 430f, 48f, 48f);
                GameApp.getSpriteBatch().setColor(Color.WHITE);
            }
            float labelX = x - half + 50f;
            float valueX = x + half - 70f;
            line(labelX, valueX, 395f, "Kills", Math.round(s.kills * count));
            line(labelX, valueX, 360f, "Damage dealt", Math.round(s.damageDealt * count));
            line(labelX, valueX, 325f, "Damage taken", Math.round(s.damageTaken * count));
            line(labelX, valueX, 290f, "Times down", s.downs);
            line(labelX, valueX, 255f, "Coins", Math.round(s.coins * count));
            line(labelX, valueX, 225f, "Perfect defends", Math.round(s.perfects * count));
            GameApp.drawTextCentered("lvlMid", "Score " + Math.round(s.score() * count), x, 195f, "amber-200");
            if (i == best && !tie && count >= 1f) {
                GameApp.drawTextCentered("lvlSmall", "TOP FIGHTER", x, 164f, "amber-400");
            }
        }
        if (shown > 1.2f) {
            GameApp.drawTextCentered("lvlMid", prompt, centerX, 100f, "white");
        }
        GameApp.endSpriteRendering();
    }

    private static void line(float labelX, float valueX, float y, String label, int value) {
        GameApp.drawText("lvlSmall", label, labelX, y, "slate-300");
        GameApp.drawText("lvlSmall", String.valueOf(value), valueX, y, "white");
    }
}
