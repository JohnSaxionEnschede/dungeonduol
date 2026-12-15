package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class Level4Screen extends ScalableGameScreen {
    String randomBoxColor = "violet-500";
    String randomBackgroundColor = "black";
    Box centeredBox = new Box();

    public Level4Screen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        centeredBox.width = 400;
        centeredBox.height = 400;
        GameApp.addFont("basic", "fonts/basic.ttf", 56, true);
        GameApp.addTexture("Level4","Textures/Level4.png");
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        // Calculate where the box would be (we draw it in the center of the world)
        float boxX = getWorldWidth() / 2 - centeredBox.width / 2;
        float boxY = getWorldHeight() / 2 - centeredBox.height / 2;

        if (GameApp.isKeyJustPressed(Input.Keys.F)) {
            GameApp.switchScreen("Boss Duel");
        }
        // Render the level screen
        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();
        GameApp.drawTexture("Level4", 0,0,getWorldWidth(),getWorldHeight());
        GameApp.drawTextCentered("basic", "Level 4", getWorldWidth() / 2, getWorldHeight() / 2, Color.WHITE);
        GameApp.endSpriteRendering();
    }
    @Override
    public void hide() {
        GameApp.disposeFont("basic");
        GameApp.disposeTexture("Level4");
    }
}
