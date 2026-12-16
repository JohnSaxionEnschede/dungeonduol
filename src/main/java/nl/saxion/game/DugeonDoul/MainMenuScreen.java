package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.game.yourgamename.YourGameScreen;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class MainMenuScreen extends ScalableGameScreen {
    public MainMenuScreen() {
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
        if (GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
            GameApp.addScreen("YourGameScreen", new YourGameScreen());
            GameApp.switchScreen("YourGameScreen");
        } else if (GameApp.isKeyJustPressed(Input.Keys.K)){
            GameApp.addScreen("Karakter", new KarakterScreen());
            GameApp.switchScreen("Karakter");
        } else if (GameApp.isKeyJustPressed(Input.Keys.S)){
            GameApp.addScreen("Shop",new Shop());
            GameApp.switchScreen("Shop");
        } else if(GameApp.isKeyJustPressed(Input.Keys.L)){
            GameApp.addScreen("LoadScreen", new LoadScreen());
            GameApp.switchScreen("LoadScreen");
        } if (GameApp.isKeyJustPressed(Input.Keys.P)){
            GameApp.addScreen("LevelSelection", new LevelSelection());
        GameApp.switchScreen("LevelSelection");
        }
//        if (GameApp.isKeyJustPressed(Input.Keys.ENTER)){
//            GameApp.addScreen("Deathscreen",new Deathscreen());
//            GameApp.switchScreen("Deathscreen");
//        }


        // Render the main menu
        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();
        GameApp.drawTexture("Menu", 0,0,getWorldWidth(),getWorldHeight());
        GameApp.drawTextCentered("basic", "Dungeon Doul", getWorldWidth()/2, getWorldHeight()/2, Color.WHITE);
        GameApp.endSpriteRendering();
    }

    @Override
    public void hide() {
        GameApp.disposeFont("basic");
        GameApp.disposeTexture("Menu");
    }
}
