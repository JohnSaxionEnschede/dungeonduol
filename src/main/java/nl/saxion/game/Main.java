package nl.saxion.game;

import nl.saxion.game.DugeonDoul.*;
import nl.saxion.game.DugeonDoul.LoadScreen;
import nl.saxion.game.DugeonDoul.Victory;
import nl.saxion.game.yourgamename.Deathscreen;
import nl.saxion.game.DugeonDoul.MainMenuScreen;
import nl.saxion.game.DugeonDoul.LoadScreen;
import nl.saxion.game.yourgamename.YourGameScreen;
import nl.saxion.game.network.OnlineLobbyScreen;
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
        GameApp.addScreen("Victory", new Victory());
        GameApp.addScreen("LoadScreen", new LoadScreen());
        GameApp.addScreen("Shop", new LoadScreen());
        GameApp.addScreen("Karakter", new KarakterScreen());
        GameApp.addScreen("LevelSelection", new LevelSelection());





        // Start game loop and show main menu screen Melvin is een furry there
        // John krijgt nog een belletje van eppstein (frank)
        GameApp.addScreen("YourGameScreen", new YourGameScreen());
        GameApp.addScreen("DeathScreen", new Deathscreen());
        GameApp.addScreen("OnlineLobby", new OnlineLobbyScreen());
        GameApp.start("Your Game Name", 800, 450, 60, false, "MainMenuScreen");
    }
}
