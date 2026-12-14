package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

public class Deathscreen extends ScalableGameScreen{
    int selectedoption= 0;
    public Deathscreen () { super(1280, 720);

    }

    @Override
    public void show() {
        GameApp.addTexture("DeathScreen", "DeathScreen/Die.png");
        GameApp.addFont("roboto", "fonts/basic.ttf", 50, true);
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
        if (GameApp.isKeyPressed(Input.Keys.F)){
            if (selectedoption==0){
                GameApp.addScreen("YourGameScreen", new YourGameScreen());
                GameApp.switchScreen("YourGameScreen");
            }
            if (selectedoption==1){
                GameApp.switchScreen("MainMenuScreen");
            }
            if (selectedoption==2){
                GameApp.switchScreen("");
            }
            if (selectedoption==3){
                GameApp.quit();
            }
        }
        if (GameApp.isKeyPressed(Input.Keys.NUMPAD_ENTER)){
            if (selectedoption==0){
                GameApp.addScreen("YourGameScreen", new YourGameScreen());
                GameApp.switchScreen("YourGameScreen");
            }
            if (selectedoption==1){
                GameApp.switchScreen("MainMenuScreen");
            }
            if (selectedoption==2){
                GameApp.switchScreen("");
            }
            if (selectedoption==3){
                GameApp.quit();
            }
        }
        GameApp.clearScreen();
        GameApp.startSpriteRendering();
        GameApp.drawTexture("DeathScreen",0,200,getWorldWidth(),getWorldHeight());
        if (selectedoption==0){

            GameApp.drawText("roboto","Retry",620,400,"red-500");
        }else {
            GameApp.drawText("roboto","Retry",620,400,"white");
        }
        if (selectedoption==1){
            GameApp.drawText("roboto","Return To Menu",620,350,"red-500");
        }else {
            GameApp.drawText("roboto","Return To Menu",620,350,"white");

        }

        if (selectedoption==2){
            GameApp.drawText("roboto","Mision Select",620,300,"red-500");
        }else {
            GameApp.drawText("roboto","Mision Select",620,300,"white");
        }
        if (selectedoption==3){
            GameApp.drawText("roboto","Quit",620,250,"red-500");
        }else {
            GameApp.drawText("roboto","Quit",620,250,"white");
        }

        GameApp.endSpriteRendering();
    }
    @Override
    public void hide() {
    GameApp.disposeTexture("DeathScreen");
    }
}
