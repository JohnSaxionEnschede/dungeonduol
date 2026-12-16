package nl.saxion.game;

import nl.saxion.game.DugeonDoul.*;
import nl.saxion.game.yourgamename.Deathscreen;
import nl.saxion.game.yourgamename.YourGameScreen;
import nl.saxion.game.yourgamename.MainMenuScreen;
import nl.saxion.gameapp.GameApp;

public class Main {
    public static void main(String[] args) {
        // Add screens
        GameApp.addScreen("MainMenuScreen", new MainMenuScreen());
        GameApp.addScreen("Level1", new Level1Screen());
        GameApp.addScreen("Level2", new Level2Screen());
        GameApp.addScreen("Level3", new Level3Screen());
        GameApp.addScreen("Level4", new Level4Screen());
        GameApp.addScreen("Boss Duel", new BossScreen());
        GameApp.addScreen("YourGameScreen", new YourGameScreen());
        GameApp.addScreen("DeathScreen", new Deathscreen());
        GameApp.start("Your Game Name", 800, 450, 60, false, "MainMenuScreen");
    }
}
