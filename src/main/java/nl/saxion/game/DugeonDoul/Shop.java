package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.game.yourgamename.StoneMenuStyle;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class Shop extends ScalableGameScreen {

    private static final String[] OPTIONS = {
            "POTIONS & SCROLLS",
            "ABILITIES"
    };

    private static final float PORTAL_W = 260f;
    private static final float PORTAL_H = 340f;
    private static final float PORTAL_Y = 350f;

    private final float[] portalX = {350f, 930f};
    private final float[] hover = new float[2];

    private int selected = 0;
    private float time = 0f;

    private float lastMouseX = -1f;
    private float lastMouseY = -1f;

    public Shop() {
        super(1280, 720);
    }

    @Override
    public void show() {

        GameApp.addTexture("Shop", "Textures/Shopp/Shop.png");

        GameApp.addTexture("PotionsPortal",
                "Textures/Shopp/PotionsPortal.png");

        GameApp.addTexture("AbilitiesPortal",
                "Textures/Shopp/Abilities.png");

        GameApp.addFont("shopFont",
                "fonts/basic.ttf", 32, true);

        selected = 0;
        time = 0f;

        hover[0] = 0f;
        hover[1] = 0f;
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        time += delta;

        if (handleInput()) {
            return;
        }

        // Vloeiende hover-animatie
        for (int i = 0; i < 2; i++) {
            float target = selected == i ? 1f : 0f;

            hover[i] = MathUtils.lerp(
                    hover[i], target,
                    Math.min(1f, delta * 8f));
        }

        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();

        // Bestaande achtergrond behouden
        GameApp.drawTexture("Shop", 0, 0,
                getWorldWidth(), getWorldHeight());

        // Portalen tekenen
        for (int i = 0; i < 2; i++) {

            String texture = i == 0
                    ? "PotionsPortal"
                    : "AbilitiesPortal";

            // Portaal wordt groter bij selectie
            float scale = 1f + hover[i] * 0.08f;

            float width = PORTAL_W * scale;
            float height = PORTAL_H * scale;

            // Zwevende animatie
            float bob = MathUtils.sin(time * 2f)
                    * 5f * hover[i];

            GameApp.drawTexture(texture,
                    portalX[i] - width / 2f,
                    PORTAL_Y - height / 2f + bob,
                    width, height);

            // Tekst onder het portaal
            StoneMenuStyle.drawShadowText(
                    "shopFont",
                    OPTIONS[i],
                    portalX[i],
                    130f,
                    StoneMenuStyle.buttonTextColor(hover[i]),
                    3f,
                    1f,
                    1f
            );

            if (selected == i) {
                StoneMenuStyle.drawShadowText(
                        "shopFont",
                        "PRESS ENTER",
                        portalX[i],
                        85f,
                        StoneMenuStyle.TEXT,
                        3f,
                        0.7f,
                        1f
                );
            }
        }

        GameApp.endSpriteRendering();
    }

    private boolean handleInput() {

        // Terug naar hoofdmenu
        if (GameApp.isKeyJustPressed(Input.Keys.BACKSPACE)) {
            GameApp.switchScreen("MainMenuScreen");
            return true;
        }

        // Toetsenbordbesturing
        if (GameApp.isKeyJustPressed(Input.Keys.A)
                || GameApp.isKeyJustPressed(Input.Keys.LEFT)) {
            selected = 0;
        }

        if (GameApp.isKeyJustPressed(Input.Keys.D)
                || GameApp.isKeyJustPressed(Input.Keys.RIGHT)) {
            selected = 1;
        }

        // Muisbesturing
        float mx = getMouseX();
        float my = getMouseY();

        int hovered = -1;

        for (int i = 0; i < 2; i++) {

            if (Math.abs(mx - portalX[i]) <= PORTAL_W / 2f
                    && Math.abs(my - PORTAL_Y) <= PORTAL_H / 2f) {

                hovered = i;
            }
        }

        if (hovered >= 0
                && (mx != lastMouseX || my != lastMouseY)) {

            selected = hovered;
        }

        lastMouseX = mx;
        lastMouseY = my;

        int activate = -1;

        // Bevestigen met toetsenbord
        if (GameApp.isKeyJustPressed(Input.Keys.ENTER)
                || GameApp.isKeyJustPressed(Input.Keys.SPACE)) {

            activate = selected;
        }

        // Bevestigen met muis
        else if (hovered >= 0
                && GameApp.isButtonJustPressed(Input.Buttons.LEFT)) {

            activate = hovered;
        }

        switch (activate) {

            case 0 -> {
                GameApp.switchScreen("ScrollsPotions");
                return true;
            }

            case 1 -> {
                GameApp.switchScreen("Abilities");
                return true;
            }
        }

        return false;
    }

    @Override
    public void hide() {

        GameApp.disposeTexture("Shop");
        GameApp.disposeTexture("ScrollsPotions");
        GameApp.disposeTexture("Abilities");
        GameApp.disposeFont("shopFont");
    }
}