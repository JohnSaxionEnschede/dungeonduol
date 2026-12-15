package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class LoadScreen extends ScalableGameScreen {
    public LoadScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        GameApp.addFont("basic", "fonts/basic.ttf", 100);
        GameApp.addTexture("Menu","Textures/Menu.png");
        GameApp.addFont("basic", "fonts/basic.ttf", 56, true);
    }

    @Override
    public void render(float delta) {
        super.render(delta);

        // When the user presses enter, go to the next screen hi
        if (GameApp.isKeyJustPressed(Input.Keys.BACK)) {
            GameApp.switchScreen("MainMenu");
        }
//        if (GameApp.isKeyJustPressed(Input.Keys.ENTER)){
//            GameApp.addScreen("Deathscreen",new Deathscreen());
//            GameApp.switchScreen("Deathscreen");
//        }


        // Render the main menu
        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();
        GameApp.drawTexture("Menu", 0,0,getWorldWidth(),getWorldHeight());
        GameApp.drawTextCentered("basic", "Dungeon Duol", getWorldWidth()/2, getWorldHeight()/2, Color.WHITE);
        GameApp.endSpriteRendering();
    }

    @Override
    public void hide() {
        GameApp.disposeFont("basic");
        GameApp.disposeTexture("Menu");
    }
}
