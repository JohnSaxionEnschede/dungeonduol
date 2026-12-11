package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class Deathscreen extends ScalableGameScreen{
    String death="you died";
    public Deathscreen () { super(1280, 720);
    }

    @Override
    public void show() {
        GameApp.addTexture("DeathScreen", "DeathScreen/Die.png");

    }
    @Override
    public void render(float delta) {
        super.render(delta);
        GameApp.clearScreen();
        GameApp.startSpriteRendering();
        GameApp.drawTexture("DeathScreen",0,200,getWorldWidth(),getWorldHeight());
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
    GameApp.disposeTexture("DeathScreen");
    }
}
