package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.game.yourgamename.CharacterCatalog;
import nl.saxion.game.yourgamename.PlayerAssets;
import nl.saxion.game.yourgamename.StoneMenuStyle;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

/**
 * Offline karakterscherm: twee spelers op één toetsenbord kiezen elk een karakter.
 * Speler 1: WASD + SPATIE, speler 2: pijltjes + NUM-1 (of NUM-ENTER). Een karakter kan maar
 * door één speler gekozen worden. ENTER (of START) begint level 1 met de gekozen karakters.
 */
public class KarakterScreen extends ScalableGameScreen {
    private static final int COLUMNS = 3;
    private static final float CARD_W = 240f;
    private static final float CARD_H = 124f;
    private static final float GAP_X = 60f;
    private static final float GAP_Y = 34f;
    private static final float FIRST_ROW_Y = 532f;
    private static final float START_BTN_Y = 72f;
    private static final float START_BTN_W = 220f;
    private static final float START_BTN_H = 50f;
    private static final String[] PLAYER_COLORS = {"green-400", "sky-400"};
    private static final Color OVERLAY = new Color(0f, 0f, 0f, 0.55f);
    private static final Color DARK_CARD = new Color(0.05f, 0.05f, 0.08f, 0.6f);

    private final int[] cursor = new int[2];
    private final int[] pick = new int[2];
    private final float[] hover = new float[CharacterCatalog.size()];
    private float startHover;
    private float time;
    private String message = "";
    private float messageTime;

    public KarakterScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        GameApp.addTexture("KarakterScreen", "Textures/Karakter.png");
        GameApp.addFont("karakterTitle", "fonts/basic.ttf", 52, true);
        GameApp.addFont("karakterText", "fonts/basic.ttf", 24, true);
        GameApp.addFont("karakterSmall", "fonts/basic.ttf", 18, true);
        GameApp.addFont("karakterBig", "fonts/basic.ttf", 64, true);
        PlayerAssets.load();
        // begin bij de vorige keuze (standaard knight en archer)
        for (int p = 0; p < 2; p++) {
            pick[p] = indexOf(DungeonLevelScreen.localCharacters[p]);
            cursor[p] = Math.max(0, pick[p]);
        }
        time = 0f;
        message = "";
    }

    private static int indexOf(String type) {
        for (int i = 0; i < CharacterCatalog.size(); i++) {
            if (type.equals(CharacterCatalog.get(i).type())) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        time += delta;
        messageTime = Math.max(0f, messageTime - delta);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE) || GameApp.isKeyJustPressed(Input.Keys.BACKSPACE)) {
            GameApp.switchScreen("MainMenuScreen");
            return;
        }
        handlePlayer(0, Input.Keys.A, Input.Keys.D, Input.Keys.W, Input.Keys.S, Input.Keys.SPACE, -1);
        handlePlayer(1, Input.Keys.LEFT, Input.Keys.RIGHT, Input.Keys.UP, Input.Keys.DOWN,
                Input.Keys.NUMPAD_1, Input.Keys.NUMPAD_ENTER);

        boolean ready = pick[0] >= 0 && pick[1] >= 0;
        boolean overStart = Math.abs(getMouseX() - getWorldWidth() / 2f) <= START_BTN_W / 2f
                && Math.abs(getMouseY() - START_BTN_Y) <= START_BTN_H / 2f;
        if (GameApp.isKeyJustPressed(Input.Keys.ENTER) || (overStart && GameApp.isButtonJustPressed(Input.Buttons.LEFT))) {
            if (ready) {
                DungeonLevelScreen.localCharacters[0] = CharacterCatalog.get(pick[0]).type();
                DungeonLevelScreen.localCharacters[1] = CharacterCatalog.get(pick[1]).type();
                GameApp.switchScreen("Level1");
                return;
            }
            showMessage("Both players have to pick a character first");
        }

        float ease = 1f - (float) Math.pow(0.8f, delta * 60f);
        for (int i = 0; i < hover.length; i++) {
            float target = i == cursor[0] || i == cursor[1] ? 1f : 0f;
            hover[i] += (target - hover[i]) * ease;
        }
        startHover += ((ready ? 1f : 0f) - startHover) * ease;
        draw(ready);
    }

    private void handlePlayer(int p, int left, int right, int up, int down, int pickKey, int pickKey2) {
        int rows = (CharacterCatalog.size() + COLUMNS - 1) / COLUMNS;
        int column = cursor[p] % COLUMNS;
        int row = cursor[p] / COLUMNS;
        if (GameApp.isKeyJustPressed(left)) {
            column = Math.max(0, column - 1);
        } else if (GameApp.isKeyJustPressed(right)) {
            column = Math.min(COLUMNS - 1, column + 1);
        } else if (GameApp.isKeyJustPressed(up)) {
            row = Math.max(0, row - 1);
        } else if (GameApp.isKeyJustPressed(down)) {
            row = Math.min(rows - 1, row + 1);
        }
        cursor[p] = Math.min(CharacterCatalog.size() - 1, row * COLUMNS + column);

        if (GameApp.isKeyJustPressed(pickKey) || (pickKey2 >= 0 && GameApp.isKeyJustPressed(pickKey2))) {
            int index = cursor[p];
            CharacterCatalog.Entry entry = CharacterCatalog.get(index);
            if (!entry.isAvailable()) {
                showMessage("This character is coming soon!");
            } else if (pick[p] == index) {
                pick[p] = -1;                     // nog eens = keuze ongedaan maken
            } else if (pick[1 - p] == index) {
                showMessage(entry.name() + " is already taken by P" + (2 - p));
            } else {
                pick[p] = index;
            }
        }
    }

    private void showMessage(String text) {
        message = text;
        messageTime = 3f;
    }

    // ---------------- tekenen ----------------

    private float cardX(int index) {
        return getWorldWidth() / 2f + 80f + (index % COLUMNS - 1) * (CARD_W + GAP_X);
    }

    private float cardY(int index) {
        return FIRST_ROW_Y - (index / COLUMNS) * (CARD_H + GAP_Y);
    }

    private void draw(boolean ready) {
        float cx = getWorldWidth() / 2f;
        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();
        GameApp.drawTexture("KarakterScreen", 0f, 0f, getWorldWidth(), getWorldHeight());
        GameApp.endSpriteRendering();

        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(0f, 0f, getWorldWidth(), getWorldHeight(), OVERLAY);
        for (int i = 0; i < CharacterCatalog.size(); i++) {
            drawCardShape(i);
        }
        StoneMenuStyle.drawButton(cx, START_BTN_Y, START_BTN_W, START_BTN_H, startHover, time, ready ? 1f : 0.45f);
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        StoneMenuStyle.drawShadowText("karakterTitle", "CHOOSE YOUR CHARACTER", cx, 660f, StoneMenuStyle.TEXT, 4f, 1f, 1f);
        for (int i = 0; i < CharacterCatalog.size(); i++) {
            drawCardContent(i);
        }
        StoneMenuStyle.drawShadowText("karakterText", "START", cx, START_BTN_Y + 2f,
                StoneMenuStyle.buttonTextColor(startHover), 2f, 1f, ready ? 1f : 0.45f);
        drawPlayerList();
        GameApp.drawTextCentered("karakterSmall",
                "P1: WASD + SPACE     P2: ARROWS + NUM-1     ENTER = start     ESC = back", cx, 22f, "slate-300");
        if (messageTime > 0f) {
            GameApp.drawTextCentered("karakterText", message, cx, 128f, "amber-300");
        }
        GameApp.endSpriteRendering();
    }

    private void drawCardShape(int index) {
        float x = cardX(index);
        float y = cardY(index);
        boolean available = CharacterCatalog.get(index).isAvailable();
        StoneMenuStyle.drawButton(x, y, CARD_W, CARD_H, available ? hover[index] : hover[index] * 0.3f,
                time, available ? 1f : 0.55f);
        if (!available) {
            GameApp.drawRect(x - CARD_W / 2f + 18f, y - CARD_H / 2f + 8f, CARD_W - 36f, CARD_H - 16f, DARK_CARD);
        }
        for (int p = 0; p < 2; p++) {
            if (pick[p] == index) {
                frame(x, y, 8f, 5f, PLAYER_COLORS[p]);              // gekozen: dikke rand
            } else if (cursor[p] == index) {
                frame(x, y, 3f + p * 5f, 2f, PLAYER_COLORS[p]);     // cursor: dunne rand
            }
        }
    }

    private static void frame(float x, float y, float margin, float thickness, String color) {
        float left = x - CARD_W / 2f - margin;
        float bottom = y - CARD_H / 2f - margin;
        float w = CARD_W + 2f * margin;
        float h = CARD_H + 2f * margin;
        GameApp.drawRect(left, bottom, w, thickness, color);
        GameApp.drawRect(left, bottom + h - thickness, w, thickness, color);
        GameApp.drawRect(left, bottom, thickness, h, color);
        GameApp.drawRect(left + w - thickness, bottom, thickness, h, color);
    }

    private void drawCardContent(int index) {
        CharacterCatalog.Entry entry = CharacterCatalog.get(index);
        float x = cardX(index);
        float y = cardY(index);
        if (!entry.isAvailable()) {
            GameApp.drawTextCentered("karakterBig", "?", x, y + 14f, "slate-400");
            GameApp.drawTextCentered("karakterSmall", "COMING SOON", x, y - 44f, "slate-300");
            return;
        }
        int frame = (int) (time / 0.13f) % entry.idleFrames();
        GameApp.drawSpritesheetFrameCentered(entry.idleSheet(), 0, frame, x, y + 4f, 190f, 190f, 0f, false, false);
        StoneMenuStyle.drawShadowText("karakterText", entry.name(), x, y - 46f,
                StoneMenuStyle.buttonTextColor(hover[index]), 2f, 1f, 1f);
        for (int p = 0; p < 2; p++) {
            if (pick[p] == index) {
                GameApp.drawTextCentered("karakterSmall", "P" + (p + 1), x, y + CARD_H / 2f + 20f, PLAYER_COLORS[p]);
            }
        }
    }

    private void drawPlayerList() {
        float x = 34f;
        float y = 560f;
        GameApp.drawText("karakterText", "PLAYERS", x, y, "white");
        for (int p = 0; p < 2; p++) {
            String choice = pick[p] >= 0 ? CharacterCatalog.get(pick[p]).name() : "choosing...";
            GameApp.drawText("karakterSmall", "P" + (p + 1) + "  " + choice, x, y - 34f - p * 28f, PLAYER_COLORS[p]);
        }
        GameApp.drawText("karakterSmall", "P1 keys: WASD", x, y - 120f, "slate-400");
        GameApp.drawText("karakterSmall", "P2 keys: ARROWS", x, y - 146f, "slate-400");
    }

    @Override
    public void hide() {
        PlayerAssets.dispose();
        GameApp.disposeTexture("KarakterScreen");
        GameApp.disposeFont("karakterTitle");
        GameApp.disposeFont("karakterText");
        GameApp.disposeFont("karakterSmall");
        GameApp.disposeFont("karakterBig");
    }
}
