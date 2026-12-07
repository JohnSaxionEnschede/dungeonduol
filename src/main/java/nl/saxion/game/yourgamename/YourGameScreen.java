package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

import java.awt.*;

public class YourGameScreen extends ScalableGameScreen {
health playerhealth = new health();

//   Player 1 health
    Rectangle Healthbar = new Rectangle(100,100);

//    player 2 health
    Rectangle Healthbarp2= new Rectangle(100,100);

//    Color for the health bar
    String healthbarcolor= "pink-500";
    private String Deathscreen;

    public YourGameScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {

        Healthbar.height=100;
        Healthbar.width=400;
    }

    @Override
    public void render(float delta) {
        super.render(delta);

//        Player 1 dmg
        GameApp.clearScreen();
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            playerhealth.healths -= 10;
            playerhealth.healths= Math.max(0, playerhealth.healths);
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            playerhealth.maxBarWidth -= 10;
            playerhealth.maxBarWidth = Math.max(0f, playerhealth.maxBarWidth);
        }
        int clampedHealth = Math.max(0, Math.min(playerhealth.health, playerhealth.maxHealth));
        Healthbar.width = (int) (playerhealth.maxBarWidth * ((float) clampedHealth / playerhealth.maxHealth));
//        player 2 dmg
        if (Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
            playerhealth.maxBarWidthp2 -= 10;
            playerhealth.maxBarWidthp2 = Math.max(0f, playerhealth.maxBarWidthp2);
        }
        clampedHealth = Math.max(0, Math.min(playerhealth.healthp2, playerhealth.maxHealthp2));
        Healthbarp2.width = (int) (playerhealth.maxBarWidthp2 * ((float) clampedHealth / playerhealth.maxHealthp2));
        if (Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
            playerhealth.healthsp2 -= 10;
            playerhealth.healthsp2= Math.max(0,playerhealth.healthsp2);
        }


//        Player 1 health position
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(75, 600, Healthbar.width, Healthbar.height, healthbarcolor);
        GameApp.endShapeRendering();
        GameApp.startSpriteRendering();
        GameApp.drawText("default", String.valueOf(playerhealth.healths), 110,646, "white");
        GameApp.endSpriteRendering();
//        Player 2 health position
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(1100, 600, Healthbarp2.width, Healthbarp2.height, healthbarcolor);
        GameApp.endShapeRendering();
        GameApp.startSpriteRendering();
        GameApp.drawText("default", String.valueOf(playerhealth.healthsp2), 1140,645, "white");
        GameApp.endSpriteRendering();
        if (playerhealth.healths == 0 && playerhealth.healthsp2==0){
            GameApp.switchScreen("Deathscreen");
        }
    }

    private String getRandomColor() {
        int randomIndex = (int)GameApp.random(0, GameApp.getAllColors().length-1);
        return GameApp.getAllColors()[randomIndex];
    }

    @Override
    public void hide() {

    }
}
