package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class Shop extends ScalableGameScreen {
    public Shop() {
        super(1280, 720);}
    String randomBoxColor = "violet-500";
    String randomBackgroundColor = "black";
    Box centeredBox = new Box();


    @Override
    public void show() {
        centeredBox.width = 400;
        centeredBox.height = 400;
        GameApp.addTexture("Shop","Textures/Shop.png");
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        // When the user presses enter, go to the next screen hi
        if (GameApp.isKeyJustPressed(Input.Keys.BACKSPACE)) {
            GameApp.switchScreen("MainMenuScreen");
        }


        // Render the main menu
        GameApp.startSpriteRendering();
        GameApp.drawTexture("Shop", 0,0,getWorldWidth(),getWorldHeight());
        GameApp.endSpriteRendering();
    }

    @Override
    public void hide() {
        GameApp.disposeTexture("Shop");
    }
}
