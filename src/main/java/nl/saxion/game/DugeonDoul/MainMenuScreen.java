package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.game.yourgamename.MenuDrop;
import nl.saxion.game.yourgamename.MenuDust;
import nl.saxion.game.yourgamename.StoneMenuStyle;
import nl.saxion.game.yourgamename.YourGameScreen;
import nl.saxion.game.network.OnlineSession;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class MainMenuScreen extends ScalableGameScreen {
    private static final String[] OPTIONS = {"START", "ONLINE", "SHOP", "LOAD GAME", "LEVELS", "Quit"};

    // Maten (wereld = 1280x720)
    private static final float PLATE_W = 640f;
    private static final float PLATE_H = 150f;
    private static final float PLATE_TARGET_Y = 520f;   // midden van het titelbord
    private static final float BTN_W = 300f;
    private static final float BTN_H = 50f;
    private static final float FIRST_BTN_Y = 390f;
    private static final float BTN_GAP = 65f;

    private final MenuDrop drop = new MenuDrop();
    private final MenuDust dust = new MenuDust();
    private final float[] btnOffsetX = new float[OPTIONS.length];
    private final float[] btnHover = new float[OPTIONS.length];
    private float time;
    private float landTime;
    private float shake;
    private int selected;
    private float lastMouseX = -1f;
    private float lastMouseY = -1f;

    public MainMenuScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        OnlineSession.end();   // terug in het menu: een online potje is voorbij
        GameApp.addTexture("Menu", "Textures/Menu.png");
        GameApp.addFont("menuTitle", "fonts/basic.ttf", 92, true);
        GameApp.addFont("menuButton", "fonts/basic.ttf", 36, true);

        time = 0f;
        shake = 0f;
        selected = 0;
        drop.reset(getWorldHeight() + PLATE_H);
        dust.clear();
        for (int i = 0; i < OPTIONS.length; i++) {
            btnOffsetX[i] = (i % 2 == 0) ? 900f : -900f;   // om en om van rechts en links
            btnHover[i] = 0f;
        }
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        time += delta;

        if (drop.update(delta, PLATE_TARGET_Y)) {
            landTime = time;
            shake = 10f;
            dust.spawn(PLATE_W / 2f, PLATE_TARGET_Y - PLATE_H / 2f);
        }
        updateButtons(delta);
        dust.update(delta);
        shake = Math.max(0f, shake - delta * 45f);

        if (handleInput()) {
            return; // scherm is gewisseld
        }

        float sx = shake > 0f ? MathUtils.random(-shake, shake) : 0f;
        float sy = shake > 0f ? MathUtils.random(-shake, shake) : 0f;
        float cx = getWorldWidth() / 2f + sx;

        GameApp.clearScreen("black");

        // Achtergrond
        GameApp.startSpriteRendering();
        GameApp.drawTexture("Menu", sx - 10f, sy - 10f, getWorldWidth() + 20f, getWorldHeight() + 20f);
        GameApp.endSpriteRendering();

        // Vormen: knoppen, torches, titelbord, stof
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        for (int i = 0; i < OPTIONS.length; i++) {
            StoneMenuStyle.drawButton(cx + btnOffsetX[i], buttonY(i) + sy, BTN_W, BTN_H, btnHover[i], time, 1f);
        }
        StoneMenuStyle.drawPlate(cx, drop.getY() + sy, PLATE_W, PLATE_H, time, 1f);
        dust.draw(getWorldWidth() / 2f, 0f, 1f);
        GameApp.endShapeRendering();

        // Tekst
        GameApp.startSpriteRendering();
        StoneMenuStyle.drawShadowText("menuTitle", "DUNGEONDUOL", cx, drop.getY() + sy - 4f,
                StoneMenuStyle.TEXT, 5f, 1f, 1f);
        for (int i = 0; i < OPTIONS.length; i++) {
            float h = btnHover[i];
            StoneMenuStyle.drawShadowText("menuButton", OPTIONS[i], cx + btnOffsetX[i], buttonY(i) + sy + 2f,
                    StoneMenuStyle.buttonTextColor(h), 3f, 1f + 0.08f * h, 1f);
        }
        GameApp.endSpriteRendering();
    }

    @Override
    public void hide() {
        GameApp.disposeTexture("Menu");
        GameApp.disposeFont("menuTitle");
        GameApp.disposeFont("menuButton");
    }

    private void updateButtons(float delta) {
        float ease = 1f - (float) Math.pow(0.82f, delta * 60f);
        for (int i = 0; i < OPTIONS.length; i++) {
            if (drop.isLanded() && time - landTime > 0.08f + i * 0.12f) {
                btnOffsetX[i] += (0f - btnOffsetX[i]) * ease;
            }
            float target = (i == selected && menuReady()) ? 1f : 0f;
            btnHover[i] += (target - btnHover[i]) * ease;
        }
    }

    private boolean menuReady() {
        return drop.isLanded() && Math.abs(btnOffsetX[OPTIONS.length - 1]) < 40f;
    }

    private boolean handleInput() {
        if (!menuReady()) {
            return false;
        }

        // sneltoetsen naar de andere schermen (uit main)
        if (GameApp.isKeyJustPressed(Input.Keys.K)) {
            GameApp.addScreen("Karakter", new KarakterScreen());
            GameApp.switchScreen("Karakter");
            return true;
        } else if (GameApp.isKeyJustPressed(Input.Keys.B)) {
            GameApp.addScreen("Shop", new Shop());
            GameApp.switchScreen("Shop");
            return true;
        } else if (GameApp.isKeyJustPressed(Input.Keys.L)) {
            GameApp.addScreen("LoadScreen", new LoadScreen());
            GameApp.switchScreen("LoadScreen");
            return true;
        } else if (GameApp.isKeyJustPressed(Input.Keys.P)) {
            GameApp.addScreen("LevelSelection", new LevelSelection());
            GameApp.switchScreen("LevelSelection");
            return true;
        }

        if (GameApp.isKeyJustPressed(Input.Keys.DOWN) || GameApp.isKeyJustPressed(Input.Keys.S)) {
            selected = (selected + 1) % OPTIONS.length;
        } else if (GameApp.isKeyJustPressed(Input.Keys.UP) || GameApp.isKeyJustPressed(Input.Keys.W)) {
            selected = (selected + OPTIONS.length - 1) % OPTIONS.length;
        }

        float mx = getMouseX();
        float my = getMouseY();
        int hovered = -1;
        for (int i = 0; i < OPTIONS.length; i++) {
            if (Math.abs(mx - getWorldWidth() / 2f) <= BTN_W / 2f && Math.abs(my - buttonY(i)) <= BTN_H / 2f) {
                hovered = i;
            }
        }
        if (hovered >= 0 && (mx != lastMouseX || my != lastMouseY)) {
            selected = hovered;
        }
        lastMouseX = mx;
        lastMouseY = my;

        int activate = -1;
        if (GameApp.isKeyJustPressed(Input.Keys.ENTER) || GameApp.isKeyJustPressed(Input.Keys.SPACE)) {
            activate = selected;
        } else if (hovered >= 0 && GameApp.isButtonJustPressed(Input.Buttons.LEFT)) {
            activate = hovered;
        }

        switch (activate) {
            case 0 -> {
                // Play: eerst kiezen spelers 1 en 2 hun karakter, daarna level 1
                GameApp.switchScreen("Karakter");
                return true;
            }
            case 1 -> {
                // TODO: ONLINE is tijdelijk losgekoppeld; hier komt eerst het wachtscherm.
                // Het wachtscherm gaat daarna verder met OnlineLobbyScreen.openAsHost() of openAsJoin()
            }
            case 2 -> {
                // TODO: optiescherm
                GameApp.switchScreen("Shop");
                return true;
            }
            case 3 ->{
                GameApp.switchScreen("LoadScreen");
                return true;
            }
            case 4 ->{
                GameApp.switchScreen("LevelSelection");
                return true;
            }
            case 5 -> GameApp.quit();
            default -> { }
        }
        return false;
    }

    private float buttonY(int i) {
        return FIRST_BTN_Y - i * BTN_GAP;
    }
}
