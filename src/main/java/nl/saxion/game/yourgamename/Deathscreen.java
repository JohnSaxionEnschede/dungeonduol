package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.viewport.FitViewport;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class Deathscreen extends ScalableGameScreen{
    String death="you died";
    public Deathscreen () { super(1280, 720);
    GameApp.loadFromBinary("YOU_DIED.png");
    }

    @Override
    public void show() {

    }
    @Override
    public void render(float delta) {
        super.render(delta);
        GameApp.clearScreen();
        GameApp.startSpriteRendering();
        GameApp.drawSpritesheetFrameCentered("YOU_DIED",50,50,1f,1f);
        GameApp.endSpriteRendering();

        if (GameApp.isKeyJustPressed(Input.Keys.R)) {
            GameApp.addScreen("YourGameScreen", new YourGameScreen());
            GameApp.switchScreen("YourGameScreen");

        }
        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            GameApp.switchScreen("MainMenuScreen");
        }
        if (GameApp.isKeyJustPressed(Input.Keys.Q)) {
            GameApp.quit();
        }
    }
    @Override
    public void hide() {

    }
}
