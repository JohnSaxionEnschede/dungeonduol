package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.viewport.FitViewport;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class Deathscreen extends ScalableGameScreen{
    String death="you died";
    public Deathscreen () { super(1280, 720);

    }

    @Override
    public void show() {

    }
    @Override
    public void render(float delta) {
        super.render(delta);
        GameApp.clearScreen();
        GameApp.startSpriteRendering();
        GameApp.drawTextCentered("default", "you died, press r to try again, escape to return to menu and q to quit", 640,360, "white");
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
