package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.utils.viewport.FitViewport;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class Deathscreen extends ScalableGameScreen{
    String death="you died";
    public Deathscreen () { super(1280, 720);

    }

    @Override
    public void show() {
        GameApp.clearScreen();
        GameApp.startSpriteRendering();
        GameApp.drawTextCentered("default", "you died", 640,360, "white");
        GameApp.endSpriteRendering();
    }

    @Override
    public void hide() {

    }
}
