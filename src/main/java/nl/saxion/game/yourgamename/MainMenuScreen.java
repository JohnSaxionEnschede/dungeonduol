package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.Gdx;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class MainMenuScreen extends ScalableGameScreen {
    private int fontReferenceScreenHeight;

    public MainMenuScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        fontReferenceScreenHeight = Math.max(1, Gdx.graphics.getHeight());
        GameApp.addFont("basic", "fonts/basic.ttf", 56);
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        // When the user presses enter, go to the next screen
        if (GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
            GameApp.addScreen("YourGameScreen", new YourGameScreen());
            GameApp.switchScreen("YourGameScreen");
        }
//        if (GameApp.isKeyJustPressed(Input.Keys.ENTER)){
//            GameApp.addScreen("Deathscreen",new Deathscreen());
//            GameApp.switchScreen("Deathscreen");
//        }


        // Render the main menu
        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();
        GameApp.getFont("basic").getData().setScale(getResponsiveFontScale());
        GameApp.drawTextCentered("basic", "Start Game (press enter)", getWorldWidth()/2, getWorldHeight()/2, "amber-500");
        GameApp.getFont("basic").getData().setScale(1f);
        GameApp.endSpriteRendering();


    }

    private float getResponsiveFontScale() {
        return (float) fontReferenceScreenHeight / Math.max(1, Gdx.graphics.getHeight());
    }

    @Override
    public void hide() {
        GameApp.disposeFont("basic");
    }
}
