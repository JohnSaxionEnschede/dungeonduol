package nl.saxion.game;

import nl.saxion.game.yourgamename.Deathscreen;
import nl.saxion.game.yourgamename.YourGameScreen;
import nl.saxion.game.yourgamename.MainMenuScreen;
import nl.saxion.gameapp.GameApp;

public class Main {
    public static void main(String[] args) {
        // Add screens
        GameApp.addScreen("MainMenuScreen", new MainMenuScreen());
        GameApp.addScreen("YourGameScreen", new YourGameScreen());
        GameApp.addScreen("DeathScreen", new Deathscreen());
        // Start game loop and show main menu screen hello there
        // test comment
        //hoi


        GameApp.start("Your Game Name", 800, 450, 60, false, "MainMenuScreen");
    }
}
