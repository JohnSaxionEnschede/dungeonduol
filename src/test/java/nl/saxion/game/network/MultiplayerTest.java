package nl.saxion.game.network;

import com.badlogic.gdx.Input;
import nl.saxion.dungeonduol.server.DungeonServer;
import nl.saxion.game.yourgamename.CharacterCatalog;
import nl.saxion.game.yourgamename.CharacterStats;
import nl.saxion.game.yourgamename.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Echte NetClients via een echte server op localhost. */
class MultiplayerTest {
    private DungeonServer server;
    private NetClient a;
    private NetClient b;
    private NetClient c;

    @BeforeEach
    void start() throws IOException {
        server = new DungeonServer(0);
        server.bind();
        Thread.ofVirtual().start(server::acceptLoop);
    }

    @AfterEach
    void stop() {
        for (NetClient client : new NetClient[]{a, b, c}) {
            if (client != null) {
                client.close();
            }
        }
        server.stop();
    }

    @Test
    void catalogHasNineCharactersOfWhichKnightAndArcherArePlayable() {
        assertEquals(9, CharacterCatalog.size());
        assertEquals("knight", CharacterCatalog.get(0).type());
        assertEquals("archer", CharacterCatalog.get(1).type());
        for (int i = 2; i < 9; i++) {
            assertFalse(CharacterCatalog.get(i).isAvailable());
        }
        assertEquals(DungeonServer.CHARACTER_COUNT, CharacterCatalog.size());
    }

    @Test
    void lobbyPicksStartAndPlayerStateFlow() throws Exception {
        a = connect(null, 1);
        String code = a.getLobbyCode();
        b = connect(code, 2);
        c = connect(code, 3);
        assertEquals("WELCOME 1 " + code, nextLine(a));
        assertEquals("JOIN 2", nextLine(a));
        assertEquals("JOIN 3", nextLine(a));
        assertEquals("WELCOME 2 " + code, nextLine(b));
        assertEquals("JOIN 1", nextLine(b));
        assertEquals("JOIN 3", nextLine(b));

        // archer voor speler 1, knight voor speler 2; speler 3 wil ook de knight: geweigerd
        a.send("PICK 1");
        assertEquals("PICKED 1 1", nextLine(a));
        assertEquals("PICKED 1 1", nextLine(b));
        b.send("PICK 0");
        assertEquals("PICKED 2 0", nextLine(a));
        assertEquals("PICKED 2 0", nextLine(b));
        skipUntil(c, "PICKED 2 0");
        c.send("PICK 0");
        assertEquals("DENIED 0", nextLine(c));

        a.send("START");
        assertEquals("START 1:1 2:0", nextLine(a));
        assertEquals("START 1:1 2:0", nextLine(b));
        skipUntil(c, "BENCHED");
        assertEquals("WELCOME 1 " + c.getLobbyCode(), nextLine(c));
        assertNotEquals(code, c.getLobbyCode());
        assertEquals(1, c.getSlot());
        assertEquals("LEAVE 3", nextLine(a));
        assertEquals("LEAVE 3", nextLine(b));

        // speler-toestand van speler 2 (knight) komt bij speler 1 op de remote knight
        Player knightOnB = newPlayer("knight", 300f);
        knightOnB.reset(120f);
        Player knightOnA = newPlayer("knight", 999f);
        knightOnA.reset(120f);
        RecordingRemote remote = new RecordingRemote();
        knightOnA.setRemoteControl(remote);
        knightOnB.takeDamage(15, Player.AttackType.NORMAL, 1f);

        StringBuilder sb = new StringBuilder("S ");
        knightOnB.writeNetworkState(sb);
        b.send(sb.toString());
        String line = nextLine(a);
        assertTrue(line.startsWith("@2 S "));
        knightOnA.applyNetworkState(line.split(" "), 2);
        assertEquals(85, knightOnA.getHealth());
        assertEquals(knightOnB.getX(), knightOnA.getX(), 0.001f);
        assertEquals(knightOnB.getAnimationSpritesheet(), knightOnA.getAnimationSpritesheet());

        // schade aan een remote speler wordt niet lokaal toegepast maar doorgestuurd
        knightOnA.takeDamage(20, Player.AttackType.HEAVY, -1f);
        assertEquals(85, knightOnA.getHealth());
        assertEquals("D 20 1 -1.0", remote.last);

        // speler 2 gaat weg: speler 1 krijgt LEAVE 2
        b.close();
        assertEquals("LEAVE 2", nextLine(a));
    }

    @Test
    void reportsFailureWhenServerIsDown() throws Exception {
        int port = server.getLocalPort();
        server.stop();
        a = new NetClient("localhost", port);
        a.host();
        waitFor(() -> a.getStatus() == NetClient.Status.FAILED);
    }

    @Test
    void wrongCodeGivesAReadableError() throws Exception {
        a = new NetClient("localhost", server.getLocalPort());
        a.join("????");
        waitFor(() -> a.getStatus() == NetClient.Status.FAILED);
        Thread.sleep(100);   // de lees-thread mag de melding niet overschrijven met "socket closed"
        assertTrue(a.getError().contains("lobbycode"), a.getError());
    }

    /** code = null: maak een nieuwe lobby. */
    private NetClient connect(String code, int expectedSlot) throws InterruptedException {
        NetClient client = new NetClient("localhost", server.getLocalPort());
        if (code == null) {
            client.host();
        } else {
            client.join(code);
        }
        waitFor(() -> client.getStatus() == NetClient.Status.CONNECTED);
        assertEquals(expectedSlot, client.getSlot());
        return client;
    }

    private static Player newPlayer(String type, float spawnX) {
        return new Player(new CharacterStats(type), spawnX, Input.Keys.A, Input.Keys.D, Input.Keys.W,
                Input.Keys.Q, Input.Keys.SHIFT_LEFT, Input.Keys.S,
                Input.Keys.SPACE, Input.Keys.B, Input.Keys.C, Input.Keys.V,
                Input.Keys.H, Input.Keys.X, Input.Keys.R, true);
    }

    private static void skipUntil(NetClient client, String expected) throws InterruptedException {
        while (!nextLine(client).equals(expected)) {
            // overslaan
        }
    }

    private static String nextLine(NetClient client) throws InterruptedException {
        long end = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < end) {
            String line = client.poll();
            if (line != null) {
                return line;
            }
            Thread.sleep(5);
        }
        throw new AssertionError("geen bericht ontvangen");
    }

    private static void waitFor(BooleanSupplier condition) throws InterruptedException {
        long end = System.currentTimeMillis() + 5000;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > end) {
                throw new AssertionError("timeout");
            }
            Thread.sleep(5);
        }
    }

    private static final class RecordingRemote implements Player.RemoteControl {
        String last;

        @Override
        public void sendDamage(int damage, Player.AttackType type, float direction) {
            last = "D " + damage + " " + type.ordinal() + " " + direction;
        }

        @Override
        public void sendKnockback(float direction, float force, float stunTime) {
            last = "K " + direction + " " + force + " " + stunTime;
        }

        @Override
        public void sendHeal(int amount) {
            last = "H " + amount;
        }
    }
}
