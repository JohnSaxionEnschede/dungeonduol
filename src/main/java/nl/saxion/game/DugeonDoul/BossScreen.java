package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class BossScreen extends ScalableGameScreen {
    String randomBoxColor = "violet-500";
    String randomBackgroundColor = "black";
    Box centeredBox = new Box();

    public BossScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        centeredBox.width = 400;
        centeredBox.height = 400;
        GameApp.addFont("basic", "fonts/basic.ttf", 56, true);
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        // Calculate where the box would be (we draw it in the center of the world)
        float boxX = getWorldWidth() / 2 - centeredBox.width / 2;
        float boxY = getWorldHeight() / 2 - centeredBox.height / 2;

        if (GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
            GameApp.switchScreen("MainMenuScreen");
        }
        // Render the level screen
        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();
        GameApp.drawTextCentered("basic", "Boss battle", getWorldWidth() / 2, getWorldHeight() / 2, Color.BLUE);
        GameApp.endSpriteRendering();
    }
    @Override
    public void hide() {
        GameApp.disposeFont("basic");
    }
}
