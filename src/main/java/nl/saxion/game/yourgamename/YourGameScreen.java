package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Input;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class YourGameScreen extends ScalableGameScreen {
    String randomBoxColor = "violet-500";
    String randomBackgroundColor = "black";
    Box centeredBox = new Box();
    boolean paused = false;

    public YourGameScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        randomBoxColor = getRandomColor();
        centeredBox.width = 400;
        centeredBox.height = 400;
        paused = false;
        GameApp.addFont("pauseMenuFont", "fonts/basic.ttf", 50);
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            paused = !paused;
        }

        // Calculate where the box would be (we draw it in the center of the world)
        float boxX = getWorldWidth() / 2 - centeredBox.width / 2;
        float boxY = getWorldHeight() / 2 - centeredBox.height / 2;

        if (!paused && GameApp.isButtonJustPressed(Input.Buttons.LEFT)) {
            float mouseX = getMouseX();
            float mouseY = getMouseY();

            if (mouseX > boxX && mouseX < boxX + centeredBox.width && mouseY > boxY && mouseY < boxY + centeredBox.height) {
                // If we pressed the box, then change the color of the box
                randomBoxColor = getRandomColor();
            } else {
                // Otherwise change the color of the background
                randomBackgroundColor = getRandomColor();
            }
        }

        // Draw elements
        GameApp.clearScreen(randomBackgroundColor);
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(boxX, boxY, centeredBox.width, centeredBox.height, randomBoxColor);
        GameApp.endShapeRendering();

        if (paused) {
            drawPauseMenu();
        }
    }

    private void drawPauseMenu() {
        float menuWidth = 700;
        float menuHeight = 400;
        float menuX = getWorldWidth() / 2 - menuWidth / 2;
        float menuY = getWorldHeight() / 2 - menuHeight / 2;

        float resumeWidth = 400;
        float resumeHeight = 90;
        float resumeX = getWorldWidth() / 2 - resumeWidth / 2;
        float resumeY = menuY + 180;

        float mainMenuWidth = 400;
        float mainMenuHeight = 90;
        float mainMenuX = getWorldWidth() / 2 - mainMenuWidth / 2;
        float mainMenuY = menuY + 70;

        if (GameApp.isButtonJustPressed(Input.Buttons.LEFT)) {
            float mouseX = getMouseX();
            float mouseY = getMouseY();

            if (isInside(mouseX, mouseY, resumeX, resumeY, resumeWidth, resumeHeight)) {
                paused = false;
            } else if (isInside(mouseX, mouseY, mainMenuX, mainMenuY, mainMenuWidth, mainMenuHeight)) {
                GameApp.switchScreen("MainMenuScreen");
            }
        }

        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(menuX, menuY, menuWidth, menuHeight, "slate-800");
        GameApp.drawRect(resumeX, resumeY, resumeWidth, resumeHeight, "emerald-600");
        GameApp.drawRect(mainMenuX, mainMenuY, mainMenuWidth, mainMenuHeight, "red-600");
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        GameApp.drawTextCentered("pauseMenuFont", "PAUZE", getWorldWidth() / 2, menuY + 330, "white");
        GameApp.drawTextCentered("pauseMenuFont", "Verder spelen", getWorldWidth() / 2, resumeY + 25, "white");
        GameApp.drawTextCentered("pauseMenuFont", "Terug naar startscherm", getWorldWidth() / 2, mainMenuY + 25, "white");
        GameApp.endSpriteRendering();
    }

    private boolean isInside(float mouseX, float mouseY, float x, float y, float width, float height) {
        return mouseX >= x && mouseX <= x + width
                && mouseY >= y && mouseY <= y + height;
    }

    private String getRandomColor() {
        int randomIndex = (int)GameApp.random(0, GameApp.getAllColors().length-1);
        return GameApp.getAllColors()[randomIndex];
    }

    @Override
    public void hide() {
        GameApp.disposeFont("pauseMenuFont");
    }
}
