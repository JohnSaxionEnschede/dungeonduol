package nl.saxion.game;

import nl.saxion.game.yourgamename.YourGameScreen;
import nl.saxion.game.yourgamename.MainMenuScreen;
import nl.saxion.gameapp.GameApp;

public class Main {
    public static void main(String[] args) {
        // Add screens
        GameApp.addScreen("MainMenuScreen", new MainMenuScreen());
        GameApp.addScreen("YourGameScreen", new YourGameScreen());

        // Start game loop and show main menu screen Melvin is een furry there
        // John krijgt nog een belletje van eppstein (frank)
        // test comment
        //hoi

        // Frank van doorn
        GameApp.start("Your Game Name", 800, 450, 60, false, "MainMenuScreen");
    }
}
