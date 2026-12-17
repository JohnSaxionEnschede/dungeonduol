package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class Deathscreen extends ScalableGameScreen{
    /** Het scherm waar "Retry" naartoe gaat (het level waarin je doodging). */
    public static String retryScreen = "YourGameScreen";
    int selectedoption= 0;
    public Deathscreen () { super(1280, 720);

    }

    //hi

    @Override
    public void show() {
        GameApp.addTexture("DeathScreen", "Textures/Die.png");
        GameApp.addFont("roboto", "fonts/basic.ttf", 35, true);
    }
    @Override
    public void render(float delta) {
        super.render(delta);
//        inputs

        if (GameApp.isKeyJustPressed(Input.Keys.S)||GameApp.isKeyJustPressed(Input.Keys.DOWN)){
        selectedoption= (selectedoption+1) %4;
        }
        if (GameApp.isKeyJustPressed(Input.Keys.W)||GameApp.isKeyJustPressed(Input.Keys.UP)){
        selectedoption= (selectedoption-1+4) %4;
        }
        if (selectedoption<0){
            selectedoption=1;
        }
        if (GameApp.isKeyPressed(Input.Keys.F) || GameApp.isKeyPressed(Input.Keys.ENTER)){
            if (selectedoption==0){
                if (retryScreen.equals("YourGameScreen")) {
                    GameApp.addScreen("YourGameScreen", new YourGameScreen());
                }
                GameApp.switchScreen(retryScreen);
            }
            if (selectedoption==1){
                GameApp.switchScreen("MainMenuScreen");
            }
            if (selectedoption==2){
                GameApp.switchScreen("LevelSelection");
            }
            if (selectedoption==3){
                GameApp.quit();
            }
        }

        GameApp.clearScreen();
        GameApp.startSpriteRendering();
        GameApp.drawTexture("DeathScreen",0,0,getWorldWidth(),getWorldHeight());
        if (selectedoption==0){

            GameApp.drawText("roboto","Retry",600,380,"red-500");
        }else {
            GameApp.drawText("roboto","Retry",600,380,"white");
        }
        if (selectedoption==1){
            GameApp.drawText("roboto","Main menu",600,340,"red-500");
        }else {
            GameApp.drawText("roboto","Main menu",600,340,"white");

        }

        if (selectedoption==2){
            GameApp.drawText("roboto","Levels",600,300,"red-500");
        }else {
            GameApp.drawText("roboto","Levels",600,300,"white");
        }
        if (selectedoption==3){
            GameApp.drawText("roboto","Quit",600,260,"red-500");
        }else {
            GameApp.drawText("roboto","Quit",600,260,"white");
        }

        GameApp.endSpriteRendering();
    }
    @Override
    public void hide() {
    GameApp.disposeTexture("DeathScreen");
    }
}
