package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.GameScreen;
import nl.saxion.gameapp.screens.ScalableGameScreen;

import java.awt.*;

public class YourGameScreen extends ScalableGameScreen {
    String randomBoxColor = "violet-500";
    String randomBackgroundColor = "black";
    Box centeredBox = new Box();

//   Player 1 health
    Rectangle Healthbar = new Rectangle(100,100);
    int maxHealth = 100;
    int health = 100;
    int healths =100;
    float maxBarWidth = 100f;
//    player 2 health
    Rectangle Healthbarp2= new Rectangle(100,100);
    int maxHealthp2=100;
    int healthp2=100;
    int healthsp2 =100;
    float maxBarWidthp2 = 100f;
//    Color for the health bar
    String healthbarcolor= "pink-500";
    private String Deathscreen;

    public YourGameScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        randomBoxColor = getRandomColor();
        centeredBox.width = 400;
        centeredBox.height = 400;
        Healthbar.height=100;
        Healthbar.width=400;
    }

    @Override
    public void render(float delta) {
        super.render(delta);

//        Player 1 dmg
        GameApp.clearScreen(randomBackgroundColor);
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            healths -= 10;
            healths= Math.max(0,healths);
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            maxBarWidth -= 10;
            maxBarWidth = Math.max(0f, maxBarWidth);
        }
        int clampedHealth = Math.max(0, Math.min(health, maxHealth));
        Healthbar.width = (int) (maxBarWidth * ((float) clampedHealth / maxHealth));
//        player 2 dmg
        if (Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
            maxBarWidthp2 -= 10;
            maxBarWidthp2 = Math.max(0f, maxBarWidthp2);
        }
        clampedHealth = Math.max(0, Math.min(healthp2, maxHealthp2));
        Healthbarp2.width = (int) (maxBarWidthp2 * ((float) clampedHealth / maxHealthp2));
        if (Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
            healthsp2 -= 10;
            healthsp2= Math.max(0,healthsp2);
        }


//        Player 1 health position
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(75, 600, Healthbar.width, Healthbar.height, healthbarcolor);
        GameApp.endShapeRendering();
        GameApp.startSpriteRendering();
        GameApp.drawText("default", String.valueOf(healths), 110,646, "white");
        GameApp.endSpriteRendering();
//        Player 2 health position
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(1100, 600, Healthbarp2.width, Healthbarp2.height, healthbarcolor);
        GameApp.endShapeRendering();
        GameApp.startSpriteRendering();
        GameApp.drawText("default", String.valueOf(healthsp2), 1140,645, "white");
        GameApp.endSpriteRendering();
        if (healths == 0 && healthsp2==0){
            GameApp.switchScreen("Deathscreen");
//            GameApp.clearScreen();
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
