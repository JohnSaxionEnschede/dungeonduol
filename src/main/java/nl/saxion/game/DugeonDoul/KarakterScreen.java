package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class KarakterScreen extends ScalableGameScreen{
    String randomBoxColor = "violet-500";
    String randomBackgroundColor = "black";
    Box centeredBox = new Box();

    public KarakterScreen() {
        super(1280, 720);
    }


    @Override
    public void show() {
        centeredBox.width = 400;
        centeredBox.height = 400;
        GameApp.addTexture("KarakterScreen","Textures/Karakter.png");
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        if (GameApp.isKeyJustPressed(Input.Keys.BACKSPACE)) {
            GameApp.switchScreen("MainMenuScreen");
        }
        // Render the level screen
        GameApp.startSpriteRendering();
        GameApp.drawTexture("KarakterScreen", 0,0,getWorldWidth(),getWorldHeight());
        GameApp.endSpriteRendering();
    }
    @Override
    public void hide() {
        GameApp.disposeTexture("KarakterScreen");
    }

}