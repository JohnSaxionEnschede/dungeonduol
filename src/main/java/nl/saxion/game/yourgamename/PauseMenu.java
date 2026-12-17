package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;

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
    private static final float BUTTON_GAP = 60f;

    private final float[] buttonY = new float[OPTIONS.length];
    private final float[] buttonScale = new float[OPTIONS.length];
    private final float[] buttonAlpha = new float[OPTIONS.length];
    private final float[] buttonXOffset = new float[OPTIONS.length];
    private final Color overlayColor = new Color(0f, 0f, 0f, 0f);
    private final Color buttonColor = new Color(1f, 1f, 1f, 0f);

    private boolean paused;
    private int selectedButton;
    private float overlayAlpha;
    private float lastMouseX;
    private float lastMouseY;
    private boolean mouseInitialized;

    public void reset(float worldHeight) {
        paused = false;
        selectedButton = 0;
        overlayAlpha = 0f;
        resetButtons(worldHeight);
    }

    public void toggle(float worldHeight) {
        paused = !paused;
        if (paused) {
            selectedButton = 0;
            resetButtons(worldHeight);
        }
    }

    public boolean isPaused() {
        return paused;
    }

    public float getOverlayAlpha() {
        return overlayAlpha;
    }

    public void update(float delta) {
        overlayAlpha = approach(overlayAlpha, paused ? 0.8f : 0f, delta * 6f);
    }

    public Action render(float delta, float centerX, float centerY, float worldWidth,
                         float worldHeight, float mouseX, float mouseY) {
        float animation = 1f - (float) Math.pow(0.8f, delta * 60f);
        int hoveredButton = -1;
        float hoverDistance = Float.MAX_VALUE;

        if (paused) {
            if (GameApp.isKeyJustPressed(com.badlogic.gdx.Input.Keys.DOWN)) {
                selectedButton = Math.min(selectedButton + 1, OPTIONS.length - 1);
            } else if (GameApp.isKeyJustPressed(com.badlogic.gdx.Input.Keys.UP)) {
                selectedButton = Math.max(selectedButton - 1, 0);
            }
        }

        // het eerste frame telt niet: een stilliggende muis mag RESUME niet overnemen
        boolean mouseMoved = mouseInitialized && (mouseX != lastMouseX || mouseY != lastMouseY);
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        mouseInitialized = true;
        for (int i = 0; i < OPTIONS.length; i++) {
            // vaste lijst van boven naar beneden: RESUME bovenaan
            float targetY = centerY + BUTTON_GAP * ((OPTIONS.length - 1) / 2f - i);
            float targetScale = i == selectedButton ? 1.5f : 1.1f;
            float targetAlpha = 1f;
            float targetXOffset = i == selectedButton ? 15f : 0f;

            buttonY[i] = lerp(buttonY[i], targetY, animation);
            buttonScale[i] = lerp(buttonScale[i], targetScale, animation);
            buttonAlpha[i] = lerp(buttonAlpha[i], targetAlpha, animation);
            buttonXOffset[i] = lerp(buttonXOffset[i], targetXOffset, animation);

            float buttonX = centerX + buttonXOffset[i];
            float distanceFromButton = Math.abs(mouseY - buttonY[i]);
            if (paused && Math.abs(mouseX - buttonX) <= 190f && distanceFromButton <= 30f
                    && (distanceFromButton < hoverDistance
                    || (distanceFromButton == hoverDistance && i == selectedButton))) {
                hoveredButton = i;
                hoverDistance = distanceFromButton;
            }
        }

        if (paused && mouseMoved && hoveredButton >= 0) {
            selectedButton = hoveredButton;
        }

        Action action = Action.NONE;
        if (paused) {
            int buttonToActivate = -1;
            if (GameApp.isButtonJustPressed(com.badlogic.gdx.Input.Buttons.LEFT) && hoveredButton >= 0) {
                buttonToActivate = hoveredButton;
            } else if (GameApp.isKeyJustPressed(com.badlogic.gdx.Input.Keys.ENTER)) {
                buttonToActivate = selectedButton;
            }

            if (buttonToActivate >= 0) {
                action = switch (buttonToActivate) {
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
        }

        overlayColor.a = overlayAlpha;
        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(
                centerX - worldWidth / 2f,
                centerY - worldHeight / 2f,
                worldWidth,
                worldHeight,
                overlayColor
        );
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        for (int i = 0; i < OPTIONS.length; i++) {
            GameApp.getFont("pauseMenuFont").getData().setScale(buttonScale[i]);
            buttonColor.set(i == selectedButton ? Color.WHITE : Color.GRAY);
            buttonColor.a = overlayAlpha * buttonAlpha[i];
            GameApp.drawTextCentered("pauseMenuFont", OPTIONS[i], centerX + buttonXOffset[i], buttonY[i], buttonColor);
        }
        GameApp.getFont("pauseMenuFont").getData().setScale(1f);
        GameApp.endSpriteRendering();
        GameApp.disableTransparency();
        return action;
    }
    // hi

    private void resetButtons(float worldHeight) {
        float centerY = worldHeight / 2f;
        for (int i = 0; i < OPTIONS.length; i++) {
            buttonY[i] = centerY;
            buttonScale[i] = 1f;
            buttonAlpha[i] = 1f;
            buttonXOffset[i] = 0f;
        }
        mouseInitialized = false;
    }

    private float lerp(float start, float end, float amount) {
        return start + (end - start) * amount;
    }

    private float approach(float start, float end, float amount) {
        if (start < end) {
            return Math.min(start + amount, end);
        }
        return Math.max(start - amount, end);
    }
}
