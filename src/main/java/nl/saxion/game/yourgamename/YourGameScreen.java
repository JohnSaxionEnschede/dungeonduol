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

    // Hier met characterType invullen welke player de knight en welke de archer is
    Player WSAD = new Player("knight");
    Player pijltjes = new Player("archer");

    // Cooldown tests
    Cooldown testCd = new Cooldown(2f); // 1 sec
    Cooldown testCd2 = new Cooldown(1f);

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

        // Frames aftellen
        testCd.update(delta);
        testCd2.update(delta);

        handlePlayerInput(delta);

        // Calculate where the box would be (we draw it in the center of the world)
        float boxX = getWorldWidth() / 2 - centeredBox.width / 2;
        float boxY = getWorldHeight() / 2 - centeredBox.height / 2;

        if (GameApp.isButtonJustPressed(Input.Buttons.LEFT)) {
            float mouseX = getMouseX();
            float mouseY = getMouseY();

            if (mouseX > boxX && mouseX < boxX + centeredBox.width && mouseY > boxY && mouseY < boxY + centeredBox.height) {
                // If we pressed the box, then change the color of the box
                randomBoxColor = getRandomColor();
            } else {
                // Otherwise change the color of the background
                randomBackgroundColor = getRandomColor();
            }
        }

        // Draw elements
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
        GameApp.drawRect(boxX, boxY, centeredBox.width, centeredBox.height, randomBoxColor);
        GameApp.endShapeRendering();

    }

    private String getRandomColor() {
        int randomIndex = (int)GameApp.random(0, GameApp.getAllColors().length-1);
        return GameApp.getAllColors()[randomIndex];
    }

    public void handlePlayerInput(float delta) {
        // Light Attack & Heavy Attack, speler 1: F & speler 2: numpad 1
        if (GameApp.isKeyJustPressed(Input.Keys.F)) {
            if (testCd.isReady()) {
                System.out.println("Speler 1: light attack!");
                testCd.start();
            } else {
                System.out.println("On cooldown!");
            }
        }
        if (GameApp.isKeyJustPressed(Input.Keys.NUMPAD_1)) {
            if (testCd2.isReady()) {
                System.out.println("Speler 2: light attack!");
                testCd2.start();
            } else {
                System.out.println("On cooldown!");
            }
        }

        // Block,


        // Dash

        // Ability 1

        // Ability 2
    }

    @Override
    public void hide() {

    }
}
