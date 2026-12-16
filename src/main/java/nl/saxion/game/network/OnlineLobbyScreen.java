package nl.saxion.game.network;

import com.badlogic.gdx.Input;
import nl.saxion.game.yourgamename.YourGameScreen;
import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

/**
 * Wachtscherm voor online spelen: verbindt met de server en wacht op een tweede speler.
 * Zodra die er is, start het spel (YourGameScreen in online-modus).
 */
public class OnlineLobbyScreen extends ScalableGameScreen {
    private NetClient net;
    private boolean startedGame;
    private float time;

    public OnlineLobbyScreen() {
        super(1280, 720);
    }

    @Override
    public void show() {
        GameApp.addFont("lobbyTitle", "fonts/basic.ttf", 56, true);
        GameApp.addFont("lobbyText", "fonts/basic.ttf", 26, true);
        startedGame = false;
        time = 0f;
        connect();
    }

    private void connect() {
        if (net != null) {
            net.close();
        }
        net = new NetClient(NetConfig.host(), NetConfig.port());
        net.connect();
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        time += delta;

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            net.close();
            GameApp.switchScreen("MainMenuScreen");
            return;
        }
        NetClient.Status status = net.getStatus();
        if (status == NetClient.Status.FAILED && GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
            connect();
            status = net.getStatus();
        }
        if (status == NetClient.Status.READY) {
            startedGame = true;
            GameApp.addScreen("OnlineGameScreen", new YourGameScreen(net));
            GameApp.switchScreen("OnlineGameScreen");
            return;
        }

        String dots = ".".repeat(1 + (int) (time * 2f) % 3);
        String line1;
        String line2;
        switch (status) {
            case CONNECTING -> {
                line1 = "Verbinden met " + net.getAddress() + dots;
                line2 = "";
            }
            case WAITING_FOR_PEER, PEER_LEFT -> {
                line1 = "Verbonden! Wachten op de tweede speler" + dots;
                line2 = "Jij speelt als " + (net.getSlot() == 1 ? "speler 1 (knight)" : "speler 2 (archer)");
            }
            case FAILED -> {
                line1 = "Verbinden mislukt: " + net.getError();
                line2 = "ENTER = opnieuw proberen";
            }
            default -> {
                line1 = "";
                line2 = "";
            }
        }

        float cx = getWorldWidth() / 2f;
        GameApp.clearScreen("slate-900");
        GameApp.startSpriteRendering();
        GameApp.drawTextCentered("lobbyTitle", "ONLINE SPELEN", cx, 520f, "amber-200");
        GameApp.drawTextCentered("lobbyText", line1, cx, 380f, "white");
        GameApp.drawTextCentered("lobbyText", line2, cx, 330f, "slate-300");
        GameApp.drawTextCentered("lobbyText", "ESC = terug naar het menu", cx, 120f, "slate-400");
        GameApp.endSpriteRendering();
    }

    @Override
    public void hide() {
        // de verbinding blijft open als het spel start; anders sluiten
        if (!startedGame && net != null) {
            net.close();
        }
        GameApp.disposeFont("lobbyTitle");
        GameApp.disposeFont("lobbyText");
    }
}
