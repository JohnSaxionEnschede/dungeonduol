package nl.saxion.game.yourgamename;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

import java.awt.*;

public class YourGameScreen extends ScalableGameScreen {
    String randomBoxColor = "violet-500";
    String randomBackgroundColor = "black";
    Box centeredBox = new Box();
    Rectangle Healthbar = new Rectangle(10,10);
    int maxHealth = 100;
    int health = 100;
    int healths=100;

    float maxBarWidth = 100f; // Set this to your full bar width

    String healthbarcolor= "pink-500";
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
        float Healthbarx= getWorldHeight() /2 -maxHealth/2;
        float Healthbary= getWorldWidth() /2 -maxHealth/2;

//        For now left mouse click is the dmg trigger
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

// 3. Draw both the bar and the number
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(Healthbarx, Healthbary, maxBarWidth, Healthbar.height, "gray-700");
        GameApp.drawRect(Healthbarx, Healthbary, Healthbar.width, Healthbar.height, healthbarcolor);
        GameApp.endShapeRendering();
        GameApp.startSpriteRendering();
        GameApp.drawText("default", String.valueOf(healths), 349,640, "white");
        GameApp.endSpriteRendering();

    }

    private String getRandomColor() {
        int randomIndex = (int)GameApp.random(0, GameApp.getAllColors().length-1);
        return GameApp.getAllColors()[randomIndex];
    }

    @Override
    public void hide() {

    }
}
