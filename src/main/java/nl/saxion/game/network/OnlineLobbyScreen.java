package nl.saxion.game.network;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import nl.saxion.game.yourgamename.CharacterCatalog;
import nl.saxion.game.yourgamename.PlayerAssets;
import nl.saxion.game.yourgamename.StoneMenuStyle;

import nl.saxion.gameapp.GameApp;
import nl.saxion.gameapp.screens.ScalableGameScreen;

/**
 * Openen vanuit een ander scherm (bijvoorbeeld het wachtscherm):
 *   HOST-knop:  OnlineLobbyScreen.openAsHost();   maakt een lobby met een nieuwe code
 *   JOIN-knop:  OnlineLobbyScreen.openAsJoin();   vraagt eerst om de code van de host
 *
 * Online karakterscherm: verbindt met de server, toont 9 karakters (3x3) en laat
 * elke speler er één kiezen. Twee spelers kunnen niet hetzelfde karakter hebben
 * (de server bewaakt dat). De host (laagste spelernummer) start het spel met ENTER
 * zodra minstens 2 spelers een karakter hebben. Zit je 60 seconden alleen, dan sluit de lobby.
 */
public class OnlineLobbyScreen extends ScalableGameScreen {
    public static final int MAX_PLAYERS = 4;
    /** Kleur per speler (P1 t/m P4), ook gebruikt in het spel. */
    public static final String[] SLOT_COLORS = {"green-400", "red-400", "sky-400", "amber-400"};

    /** Zo lang (seconden) wacht je alleen in een lobby voordat hij sluit. */
    private static final float WAIT_SECONDS = 60f;
    private static final int CODE_LENGTH = 4;

    private static final int COLUMNS = 3;
    private static final float CARD_W = 240f;
    private static final float CARD_H = 124f;
    private static final float GAP_X = 60f;
    private static final float GAP_Y = 34f;
    private static final float GRID_OFFSET_X = 80f;   // links is plek voor de spelerslijst
    private static final float FIRST_ROW_Y = 532f;
    private static final float START_BTN_Y = 72f;
    private static final float START_BTN_W = 220f;
    private static final float START_BTN_H = 50f;
    private static final Color OVERLAY = new Color(0f, 0f, 0f, 0.55f);
    private static final Color DARK_CARD = new Color(0.05f, 0.05f, 0.08f, 0.6f);

    private static boolean joining;   // true = JOIN (code intypen), false = HOST (nieuwe lobby)

    private final StringBuilder typedCode = new StringBuilder();
    private boolean typingCode;
    private float waitLeft = WAIT_SECONDS;
    private boolean waitedTooLong;

    private NetClient net;
    private boolean startedGame;
    private float time;
    private int mySlot;
    private final boolean[] present = new boolean[MAX_PLAYERS];
    private final int[] picks = new int[MAX_PLAYERS];
    private final float[] hover = new float[CharacterCatalog.size()];
    private int cursor;
    private float startHover;
    private String message = "";
    private float messageTime;
    private float lastMouseX = -1f;
    private float lastMouseY = -1f;

    public OnlineLobbyScreen() {
        super(1280, 720);
    }

    /** Voor de HOST-knop: maak een nieuwe lobby. */
    public static void openAsHost() {
        joining = false;
        GameApp.switchScreen("OnlineLobby");
    }

    /** Voor de JOIN-knop: typ de code van de host in. */
    public static void openAsJoin() {
        joining = true;
        GameApp.switchScreen("OnlineLobby");
    }

    @Override
    public void show() {
        OnlineSession.end();   // een vorig online potje is voorbij
        GameApp.addFont("lobbyTitle", "fonts/basic.ttf", 52, true);
        GameApp.addFont("lobbyText", "fonts/basic.ttf", 24, true);
        GameApp.addFont("lobbySmall", "fonts/basic.ttf", 18, true);
        GameApp.addFont("lobbyBig", "fonts/basic.ttf", 64, true);
        GameApp.addTexture("lobbyBackground", "Textures/Karakter.png");
        PlayerAssets.load();
        startedGame = false;
        time = 0f;
        cursor = 0;
        message = "";
        typedCode.setLength(0);
        open();
    }

    /** Begin (opnieuw): de host verbindt meteen, wie wil joinen typt eerst de code. */
    private void open() {
        closeConnection();
        resetLobby(0);
        waitLeft = WAIT_SECONDS;
        waitedTooLong = false;
        typingCode = joining;
        if (!joining) {
            net = new NetClient(NetConfig.host(), NetConfig.port());
            net.host();
        }
    }

    private void joinTypedCode() {
        closeConnection();
        typingCode = false;
        net = new NetClient(NetConfig.host(), NetConfig.port());
        net.join(typedCode.toString());
    }

    private void closeConnection() {
        if (net != null) {
            net.close();
            net = null;
        }
    }

    private void resetLobby(int slot) {
        mySlot = slot;
        for (int i = 0; i < MAX_PLAYERS; i++) {
            present[i] = i == slot - 1;
            picks[i] = -1;
        }
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        time += delta;
        messageTime = Math.max(0f, messageTime - delta);

        if (GameApp.isKeyJustPressed(Input.Keys.ESCAPE)) {
            closeConnection();
            GameApp.switchScreen("MainMenuScreen");
            return;
        }
        if (typingCode) {
            handleCodeTyping();
        } else if (waitedTooLong) {
            if (GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
                open();
            }
        } else if (processMessages()) {
            return;   // het spel is gestart
        } else if (net.getStatus() == NetClient.Status.FAILED) {
            if (joining) {
                // verkeerde code of geen verbinding: terug naar het intypen, de code blijft staan
                showMessage("Joinen mislukt: " + net.getError());
                open();
            } else if (GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
                open();
            }
        }

        if (inLobby()) {
            updateWaiting(delta);
        }
        boolean inLobby = inLobby();   // kan net voorbij zijn: de wachttijd is om
        if (inLobby) {
            handleInput();
        }
        updateHover(delta, inLobby);
        draw(inLobby);
    }

    private boolean inLobby() {
        return net != null && net.getStatus() == NetClient.Status.CONNECTED && mySlot > 0;
    }

    /** Aftellen zolang je alleen bent; komt er iemand bij, dan begint de tijd weer vooraan. */
    private void updateWaiting(float delta) {
        if (!isAlone()) {
            waitLeft = WAIT_SECONDS;
            return;
        }
        waitLeft -= delta;
        if (waitLeft <= 0f) {
            waitedTooLong = true;
            closeConnection();
        }
    }

    private boolean isAlone() {
        int count = 0;
        for (boolean there : present) {
            if (there) {
                count++;
            }
        }
        return count <= 1;
    }

    private void handleCodeTyping() {
        for (int i = 0; i < 26; i++) {
            if (GameApp.isKeyJustPressed(Input.Keys.A + i)) {
                typeCharacter((char) ('A' + i));
            }
        }
        for (int i = 0; i < 10; i++) {
            if (GameApp.isKeyJustPressed(Input.Keys.NUM_0 + i) || GameApp.isKeyJustPressed(Input.Keys.NUMPAD_0 + i)) {
                typeCharacter((char) ('0' + i));
            }
        }
        if (GameApp.isKeyJustPressed(Input.Keys.BACKSPACE) && !typedCode.isEmpty()) {
            typedCode.setLength(typedCode.length() - 1);
        }
        if (GameApp.isKeyJustPressed(Input.Keys.ENTER)) {
            if (typedCode.length() == CODE_LENGTH) {
                joinTypedCode();
            } else {
                showMessage("Een lobbycode heeft " + CODE_LENGTH + " tekens");
            }
        }
    }

    private void typeCharacter(char character) {
        if (typedCode.length() < CODE_LENGTH) {
            typedCode.append(character);
        }
    }

    // ---------------- berichten van de server ----------------

    /** Geeft true terug als het spel gestart is (dan is het scherm al gewisseld). */
    private boolean processMessages() {
        String line;
        while ((line = net.poll()) != null) {
            String[] parts = line.split(" ");
            try {
                switch (parts[0]) {
                    case "WELCOME" -> resetLobby(Integer.parseInt(parts[1]));
                    case "JOIN" -> present[slotIndex(parts[1])] = true;
                    case "LEAVE" -> {
                        present[slotIndex(parts[1])] = false;
                        picks[slotIndex(parts[1])] = -1;
                    }
                    case "PICKED" -> picks[slotIndex(parts[1])] = Integer.parseInt(parts[2]);
                    case "UNPICKED" -> picks[slotIndex(parts[1])] = -1;
                    case "DENIED" -> showMessage("Dat karakter is al gekozen");
                    case "BENCHED" -> showMessage("Het spel begon zonder jou (je had geen karakter). Je zit nu in een nieuwe lobby.");
                    case "START" -> {
                        startGame(parts);
                        return true;
                    }
                    default -> { }   // berichten van andere spelers ("@2 ...") horen bij het spel
                }
            } catch (RuntimeException e) {
                // kapot bericht: negeren
            }
        }
        return false;
    }

    private static int slotIndex(String slot) {
        return Integer.parseInt(slot) - 1;
    }

    private void startGame(String[] parts) {
        int[] roster = {-1, -1, -1, -1};
        for (int i = 1; i < parts.length; i++) {
            String[] pair = parts[i].split(":");
            roster[slotIndex(pair[0])] = Integer.parseInt(pair[1]);
        }
        startedGame = true;
        // het spel: dezelfde dungeon als offline, vanaf level 1
        OnlineSession.start(net, mySlot, roster);
        GameApp.switchScreen("Level1");
    }

    // ---------------- invoer ----------------

    private void handleInput() {
        int rows = (CharacterCatalog.size() + COLUMNS - 1) / COLUMNS;
        int column = cursor % COLUMNS;
        int row = cursor / COLUMNS;
        if (GameApp.isKeyJustPressed(Input.Keys.LEFT) || GameApp.isKeyJustPressed(Input.Keys.A)) {
            column = Math.max(0, column - 1);
        } else if (GameApp.isKeyJustPressed(Input.Keys.RIGHT) || GameApp.isKeyJustPressed(Input.Keys.D)) {
            column = Math.min(COLUMNS - 1, column + 1);
        } else if (GameApp.isKeyJustPressed(Input.Keys.UP) || GameApp.isKeyJustPressed(Input.Keys.W)) {
            row = Math.max(0, row - 1);
        } else if (GameApp.isKeyJustPressed(Input.Keys.DOWN) || GameApp.isKeyJustPressed(Input.Keys.S)) {
            row = Math.min(rows - 1, row + 1);
        }
        cursor = Math.min(CharacterCatalog.size() - 1, row * COLUMNS + column);

        float mx = getMouseX();
        float my = getMouseY();
        boolean mouseMoved = mx != lastMouseX || my != lastMouseY;
        lastMouseX = mx;
        lastMouseY = my;
        int hovered = -1;
        for (int i = 0; i < CharacterCatalog.size(); i++) {
            if (Math.abs(mx - cardX(i)) <= CARD_W / 2f && Math.abs(my - cardY(i)) <= CARD_H / 2f) {
                hovered = i;
            }
        }
        if (hovered >= 0 && mouseMoved) {
            cursor = hovered;
        }
        boolean overStart = isHost() && Math.abs(mx - getWorldWidth() / 2f) <= START_BTN_W / 2f
                && Math.abs(my - START_BTN_Y) <= START_BTN_H / 2f;

        boolean click = GameApp.isButtonJustPressed(Input.Buttons.LEFT);
        if (GameApp.isKeyJustPressed(Input.Keys.SPACE) || (click && hovered >= 0)) {
            choose(click ? hovered : cursor);
        } else if (GameApp.isKeyJustPressed(Input.Keys.ENTER) || (click && overStart)) {
            if (isHost() && myPick() >= 0) {
                tryStart();
            } else {
                choose(cursor);
            }
        }
    }

    private void choose(int index) {
        CharacterCatalog.Entry entry = CharacterCatalog.get(index);
        if (!entry.isAvailable()) {
            showMessage("Dit karakter komt nog: coming soon!");
        } else if (myPick() == index) {
            net.send("UNPICK");
        } else if (pickedBy(index) > 0) {
            showMessage(entry.name() + " is al gekozen door speler " + pickedBy(index));
        } else {
            net.send("PICK " + index);
        }
    }

    private void tryStart() {
        if (pickedCount() < 2) {
            showMessage("Wacht tot er nog een speler een karakter kiest");
        } else {
            net.send("START");
        }
    }

    private void showMessage(String text) {
        message = text;
        messageTime = 3f;
    }

    private int myPick() {
        return mySlot > 0 ? picks[mySlot - 1] : -1;
    }

    /** Slot (1..4) van de speler die dit karakter heeft, of 0. */
    private int pickedBy(int index) {
        for (int i = 0; i < MAX_PLAYERS; i++) {
            if (present[i] && picks[i] == index) {
                return i + 1;
            }
        }
        return 0;
    }

    private int pickedCount() {
        int count = 0;
        for (int i = 0; i < MAX_PLAYERS; i++) {
            if (present[i] && picks[i] >= 0) {
                count++;
            }
        }
        return count;
    }

    private int hostSlot() {
        for (int i = 0; i < MAX_PLAYERS; i++) {
            if (present[i]) {
                return i + 1;
            }
        }
        return 0;
    }

    private boolean isHost() {
        return mySlot > 0 && hostSlot() == mySlot;
    }

    private void updateHover(float delta, boolean inLobby) {
        float ease = 1f - (float) Math.pow(0.8f, delta * 60f);
        for (int i = 0; i < hover.length; i++) {
            float target = inLobby && i == cursor ? 1f : 0f;
            hover[i] += (target - hover[i]) * ease;
        }
        float startTarget = inLobby && isHost() && myPick() >= 0 && pickedCount() >= 2 ? 1f : 0f;
        startHover += (startTarget - startHover) * ease;
    }

    // ---------------- tekenen ----------------

    private float cardX(int index) {
        int column = index % COLUMNS;
        return getWorldWidth() / 2f + GRID_OFFSET_X + (column - 1) * (CARD_W + GAP_X);
    }

    private float cardY(int index) {
        int row = index / COLUMNS;
        return FIRST_ROW_Y - row * (CARD_H + GAP_Y);
    }

    private void draw(boolean inLobby) {
        float cx = getWorldWidth() / 2f;
        GameApp.clearScreen("black");
        GameApp.startSpriteRendering();
        GameApp.drawTexture("lobbyBackground", 0f, 0f, getWorldWidth(), getWorldHeight());
        GameApp.endSpriteRendering();

        GameApp.enableTransparency();
        GameApp.startShapeRenderingFilled();
        GameApp.drawRect(0f, 0f, getWorldWidth(), getWorldHeight(), OVERLAY);
        if (inLobby) {
            for (int i = 0; i < CharacterCatalog.size(); i++) {
                drawCardShape(i);
            }
            if (isHost()) {
                StoneMenuStyle.drawButton(cx, START_BTN_Y, START_BTN_W, START_BTN_H, startHover, time,
                        myPick() >= 0 && pickedCount() >= 2 ? 1f : 0.45f);
            }
        }
        if (typingCode) {
            for (int i = 0; i < CODE_LENGTH; i++) {
                StoneMenuStyle.drawButton(codeX(i), 380f, 110f, 120f, i == typedCode.length() ? 1f : 0f, time, 1f);
            }
        }
        GameApp.endShapeRendering();

        GameApp.startSpriteRendering();
        StoneMenuStyle.drawShadowText("lobbyTitle", typingCode ? "TYP DE LOBBYCODE" : "KIES JE KARAKTER",
                cx, 660f, StoneMenuStyle.TEXT, 4f, 1f, 1f);
        if (inLobby) {
            for (int i = 0; i < CharacterCatalog.size(); i++) {
                drawCardContent(i);
            }
            drawPlayerList();
            GameApp.drawText("lobbySmall", "LOBBYCODE", 34f, 690f, "slate-300");
            GameApp.drawText("lobbyTitle", net.getLobbyCode(), 34f, 640f, "amber-300");
            if (isAlone()) {
                // rechtsboven: hoe lang je nog op een andere speler wacht
                int seconds = (int) Math.ceil(waitLeft);
                GameApp.drawTextCentered("lobbySmall", "WACHTEN OP SPELER", 1160f, 698f, "slate-300");
                GameApp.drawTextCentered("lobbyTitle", String.valueOf(seconds), 1160f, 660f,
                        seconds <= 10 ? "red-400" : "white");
            }
            if (isHost()) {
                StoneMenuStyle.drawShadowText("lobbyText", "START", cx, START_BTN_Y + 2f,
                        StoneMenuStyle.buttonTextColor(startHover), 2f, 1f, myPick() >= 0 && pickedCount() >= 2 ? 1f : 0.45f);
            }
            GameApp.drawTextCentered("lobbySmall",
                    "Pijltjes/WASD + SPATIE of klik = kiezen"
                            + (isHost() ? "    ENTER = start" : "    de host (laagste speler) start het spel")
                            + "    ESC = terug",
                    cx, 22f, "slate-300");
        } else if (typingCode) {
            for (int i = 0; i < typedCode.length(); i++) {
                GameApp.drawTextCentered("lobbyBig", String.valueOf(typedCode.charAt(i)), codeX(i), 384f, "white");
            }
            GameApp.drawTextCentered("lobbyText", "Vraag de code aan de host", cx, 270f, "slate-300");
            GameApp.drawTextCentered("lobbySmall", "ENTER = join    BACKSPACE = wissen    ESC = terug naar het menu",
                    cx, 22f, "slate-300");
        } else {
            String text;
            if (waitedTooLong) {
                text = "Er kwam niemand binnen, de lobby is gesloten.   (ENTER = opnieuw)";
            } else if (net.getStatus() == NetClient.Status.FAILED) {
                text = "Verbinden mislukt: " + net.getError() + "   (ENTER = opnieuw)";
            } else {
                text = "Verbinden met " + net.getAddress() + ".".repeat(1 + (int) (time * 2f) % 3);
            }
            GameApp.drawTextCentered("lobbyText", text, cx, 360f, "white");
            GameApp.drawTextCentered("lobbySmall", "ESC = terug naar het menu", cx, 22f, "slate-300");
        }
        if (messageTime > 0f) {
            GameApp.drawTextCentered("lobbyText", message, cx, 128f, "amber-300");
        }
        GameApp.endSpriteRendering();
    }

    private float codeX(int index) {
        return getWorldWidth() / 2f + (index - (CODE_LENGTH - 1) / 2f) * 130f;
    }

    private void drawCardShape(int index) {
        float x = cardX(index);
        float y = cardY(index);
        boolean available = CharacterCatalog.get(index).isAvailable();
        StoneMenuStyle.drawButton(x, y, CARD_W, CARD_H, available ? hover[index] : hover[index] * 0.3f,
                time, available ? 1f : 0.55f);
        if (!available) {
            GameApp.drawRect(x - CARD_W / 2f + 18f, y - CARD_H / 2f + 8f, CARD_W - 36f, CARD_H - 16f, DARK_CARD);
        }
        int owner = pickedBy(index);
        if (owner > 0) {
            // gekleurde rand in de kleur van de speler die hem koos
            String color = SLOT_COLORS[owner - 1];
            float left = x - CARD_W / 2f - 8f;
            float bottom = y - CARD_H / 2f - 8f;
            float w = CARD_W + 16f;
            float h = CARD_H + 16f;
            GameApp.drawRect(left, bottom, w, 5f, color);
            GameApp.drawRect(left, bottom + h - 5f, w, 5f, color);
            GameApp.drawRect(left, bottom, 5f, h, color);
            GameApp.drawRect(left + w - 5f, bottom, 5f, h, color);
        }
    }

    private void drawCardContent(int index) {
        CharacterCatalog.Entry entry = CharacterCatalog.get(index);
        float x = cardX(index);
        float y = cardY(index);
        if (!entry.isAvailable()) {
            GameApp.drawTextCentered("lobbyBig", "?", x, y + 14f, "slate-400");
            GameApp.drawTextCentered("lobbySmall", "COMING SOON", x, y - 44f, "slate-300");
            return;
        }
        int frame = (int) (time / 0.13f) % entry.idleFrames();
        GameApp.drawSpritesheetFrameCentered(entry.idleSheet(), 0, frame, x, y + 4f, 190f, 190f, 0f, false, false);
        StoneMenuStyle.drawShadowText("lobbyText", entry.name(), x, y - 46f,
                StoneMenuStyle.buttonTextColor(hover[index]), 2f, 1f, 1f);
        int owner = pickedBy(index);
        if (owner > 0) {
            String label = "P" + owner + (owner == mySlot ? " (JIJ)" : "");
            GameApp.drawTextCentered("lobbySmall", label, x, y + CARD_H / 2f + 20f, SLOT_COLORS[owner - 1]);
        }
    }

    private void drawPlayerList() {
        // links onder: wie zit er in de lobby en wat heeft hij gekozen
        float x = 34f;
        float y = 560f;
        GameApp.drawText("lobbyText", "SPELERS", x, y, "white");
        for (int i = 0; i < MAX_PLAYERS; i++) {
            String text;
            if (!present[i]) {
                text = "P" + (i + 1) + "  -";
            } else {
                text = "P" + (i + 1) + "  " + (picks[i] >= 0 ? CharacterCatalog.get(picks[i]).name() : "kiest...")
                        + (i + 1 == mySlot ? "  (jij)" : "")
                        + (i + 1 == hostSlot() ? "  host" : "");
            }
            GameApp.drawText("lobbySmall", text, x, y - 34f - i * 28f, present[i] ? SLOT_COLORS[i] : "slate-500");
        }
    }

    @Override
    public void hide() {
        // de verbinding blijft open als het spel start; anders sluiten
        if (!startedGame && net != null) {
            net.close();
        }
        PlayerAssets.dispose();
        GameApp.disposeTexture("lobbyBackground");
        GameApp.disposeFont("lobbyTitle");
        GameApp.disposeFont("lobbyText");
        GameApp.disposeFont("lobbySmall");
        GameApp.disposeFont("lobbyBig");
    }
}
