package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;

/**
 * Pauzemenu in dezelfde stenen stijl als het startscherm: het "PAUSED"-bord valt naar beneden,
 * de knoppen schuiven binnen en de geselecteerde knop krijgt torches.
 */
public class PauseMenu {
    public enum Action {
        NONE,
        RESUME,
        RESTART,
        MAIN_MENU,
        EXIT
    }

    private static final String[] OPTIONS = {"RESUME", "RESTART", "MAIN MENU", "EXIT"};
    private static final float MAX_OVERLAY_ALPHA = 0.8f;

    // Maten, relatief ten opzichte van het midden van het scherm
    private static final float PLATE_W = 440f;
    private static final float PLATE_H = 110f;
    private static final float PLATE_OFFSET_Y = 205f;
    private static final float BTN_W = 300f;
    private static final float BTN_H = 56f;
    private static final float FIRST_BTN_OFFSET_Y = 70f;
    private static final float BTN_GAP = 78f;
    private static final float SLIDE_DISTANCE = 900f;

    private final MenuDrop drop = new MenuDrop();
    private final MenuDust dust = new MenuDust();
    private final float[] btnOffsetX = new float[OPTIONS.length];
    private final float[] btnHover = new float[OPTIONS.length];
    private final Color overlayColor = new Color(0f, 0f, 0f, 0f);

    private boolean paused;
    private int selectedButton;
    private float overlayAlpha;
    private float time;
    private float landTime;
    private float shake;
    private float lastMouseX;
    private float lastMouseY;
    private boolean mouseInitialized;

    public void reset(float worldHeight) {
        paused = false;
        selectedButton = 0;
        overlayAlpha = 0f;
        resetAnimation(worldHeight);
    }

    public void toggle(float worldHeight) {
        paused = !paused;
        if (paused) {
            selectedButton = 0;
            resetAnimation(worldHeight);
        }
    }

    public boolean isPaused() {
        return paused;
    }

    public float getOverlayAlpha() {
        return overlayAlpha;
    }

    public void update(float delta) {
        overlayAlpha = approach(overlayAlpha, paused ? MAX_OVERLAY_ALPHA : 0f, delta * 6f);
        if (!paused) {
            return; // bij sluiten alleen uitfaden
        }

        time += delta;
        if (drop.update(delta, PLATE_OFFSET_Y)) {
            landTime = time;
            shake = 8f;
            dust.spawn(PLATE_W / 2f, PLATE_OFFSET_Y - PLATE_H / 2f);
        }
        float ease = 1f - (float) Math.pow(0.82f, delta * 60f);
        for (int i = 0; i < OPTIONS.length; i++) {
            if (drop.isLanded() && time - landTime > 0.06f + i * 0.09f) {
                btnOffsetX[i] += (0f - btnOffsetX[i]) * ease;
            }
            float target = (i == selectedButton && menuReady()) ? 1f : 0f;
            btnHover[i] += (target - btnHover[i]) * ease;
        }
        dust.update(delta);
        shake = Math.max(0f, shake - delta * 45f);
    }

    public Action render(float delta, float centerX, float centerY, float worldWidth,
                         float worldHeight, float mouseX, float mouseY) {
        Action action = paused && menuReady() ? handleInput(centerX, centerY, mouseX, mouseY) : Action.NONE;

        float alpha = Math.min(1f, overlayAlpha / MAX_OVERLAY_ALPHA);
        float sx = shake > 0f ? MathUtils.random(-shake, shake) : 0f;
        float sy = shake > 0f ? MathUtils.random(-shake, shake) : 0f;
        float cx = centerX + sx;
        float cy = centerY + sy;

        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        // donkere laag over het spel
        overlayColor.a = overlayAlpha;
        GameApp.drawRect(centerX - worldWidth / 2f, centerY - worldHeight / 2f, worldWidth, worldHeight, overlayColor);
        // knoppen, titelbord, stof
        for (int i = 0; i < OPTIONS.length; i++) {
            StoneMenuStyle.drawButton(cx + btnOffsetX[i], cy + buttonOffsetY(i), BTN_W, BTN_H,
                    btnHover[i], time, alpha);
        }
        StoneMenuStyle.drawPlate(cx, cy + drop.getY(), PLATE_W, PLATE_H, time, alpha);
        dust.draw(centerX, centerY, alpha);
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        StoneMenuStyle.drawShadowText("pauseTitleFont", "PAUSED", cx, cy + drop.getY() - 2f,
                StoneMenuStyle.TEXT, 4f, 1f, alpha);
        for (int i = 0; i < OPTIONS.length; i++) {
            float h = btnHover[i];
            StoneMenuStyle.drawShadowText("pauseMenuFont", OPTIONS[i], cx + btnOffsetX[i], cy + buttonOffsetY(i) + 2f,
                    StoneMenuStyle.buttonTextColor(h), 3f, 1f + 0.08f * h, alpha);
        }
        GameApp.endSpriteRendering();
        GameApp.disableTransparency();
        return action;
    }

    // Pijltjes omhoog/omlaag, Enter, en muis (hover + klik)
    private Action handleInput(float centerX, float centerY, float mouseX, float mouseY) {
        if (GameApp.isKeyJustPressed(Input.Keys.DOWN)) {
            selectedButton = (selectedButton + 1) % OPTIONS.length;
        } else if (GameApp.isKeyJustPressed(Input.Keys.UP)) {
            selectedButton = (selectedButton + OPTIONS.length - 1) % OPTIONS.length;
        }

        int hoveredButton = -1;
        for (int i = 0; i < OPTIONS.length; i++) {
            if (Math.abs(mouseX - centerX) <= BTN_W / 2f
                    && Math.abs(mouseY - (centerY + buttonOffsetY(i))) <= BTN_H / 2f) {
                hoveredButton = i;
            }
        }
        boolean mouseMoved = !mouseInitialized || mouseX != lastMouseX || mouseY != lastMouseY;
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        mouseInitialized = true;
        if (mouseMoved && hoveredButton >= 0) {
            selectedButton = hoveredButton;
        }

        int buttonToActivate = -1;
        if (hoveredButton >= 0 && GameApp.isButtonJustPressed(Input.Buttons.LEFT)) {
            buttonToActivate = hoveredButton;
        } else if (GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
            buttonToActivate = selectedButton;
        }

        return switch (buttonToActivate) {
            case -1 -> Action.NONE;
            case 0 -> {
                paused = false;
                yield Action.RESUME;
            }
            case 1 -> Action.RESTART;
            case 2 -> Action.MAIN_MENU;
            case 3 -> Action.EXIT;
            default -> throw new IllegalStateException("Unknown pause menu option: " + buttonToActivate);
        };
    }

    private void resetAnimation(float worldHeight) {
        time = 0f;
        landTime = 0f;
        shake = 0f;
        drop.reset(worldHeight / 2f + PLATE_H);   // net boven de bovenrand van het scherm
        dust.clear();
        for (int i = 0; i < OPTIONS.length; i++) {
            btnOffsetX[i] = (i % 2 == 0) ? SLIDE_DISTANCE : -SLIDE_DISTANCE;
            btnHover[i] = 0f;
        }
        mouseInitialized = false;
    }

    private boolean menuReady() {
        return drop.isLanded() && Math.abs(btnOffsetX[OPTIONS.length - 1]) < 40f;
    }

    private float buttonOffsetY(int i) {
        return FIRST_BTN_OFFSET_Y - i * BTN_GAP;
    }

    private float approach(float start, float end, float amount) {
        if (start < end) {
            return Math.min(start + amount, end);
        }
        return Math.max(start - amount, end);
    }
}
