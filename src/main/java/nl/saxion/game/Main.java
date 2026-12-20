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
        GameApp.addScreen("Shop", new Shop());
        GameApp.addScreen("ScrollsPotions", new ScrollsPotions());
        GameApp.addScreen("Abilities", new Abilities());
        GameApp.addScreen("Karakter", new KarakterScreen());
        GameApp.addScreen("LevelSelection", new LevelSelection());
        GameApp.addScreen("YourGameScreen", new YourGameScreen());
        GameApp.addScreen("DeathScreen", new Deathscreen());
        GameApp.addScreen("OnlineLobby", new OnlineLobbyScreen());
        GameApp.start("Dungeon Duol", 1920, 1080, 60, false, "MainMenuScreen");
    }
}
