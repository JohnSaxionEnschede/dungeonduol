package nl.saxion.game.network;

import com.badlogic.gdx.Input;
import nl.saxion.dungeonduol.server.DungeonServer;
import nl.saxion.game.yourgamename.CharacterStats;
import nl.saxion.game.yourgamename.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Twee echte NetClients via een echte server op localhost. */
class MultiplayerTest {
    private DungeonServer server;
    private NetClient a;
    private NetClient b;

    @BeforeEach
    void start() throws IOException {
        server = new DungeonServer(0);
        server.bind();
        Thread.ofVirtual().start(server::acceptLoop);
    }

    @AfterEach
    void stop() {
        if (a != null) {
            a.close();
        }
        if (b != null) {
            b.close();
        }
        server.stop();
    }

    @Test
    void twoClientsGetSlotsAndExchangePlayerState() throws Exception {
        a = new NetClient("localhost", server.getLocalPort());
        a.connect();
        waitFor(() -> a.getStatus() == NetClient.Status.WAITING_FOR_PEER);
        b = new NetClient("localhost", server.getLocalPort());
        b.connect();
        waitFor(() -> a.getStatus() == NetClient.Status.READY && b.getStatus() == NetClient.Status.READY);

        assertEquals(1, a.getSlot());
        assertTrue(a.isHost());
        assertEquals(2, b.getSlot());
        assertEquals("PEER_JOINED", nextLine(a));
        assertEquals("PEER_JOINED", nextLine(b));

        // speler-toestand van A (knight) gaat naar B en komt daar op de remote knight
        Player knightOnA = newPlayer("knight", 120f);
        knightOnA.reset(120f);
        Player knightOnB = newPlayer("knight", 999f);
        knightOnB.reset(120f);
        knightOnB.setRemoteControl(new RecordingRemote());
        knightOnA.takeDamage(15, Player.AttackType.NORMAL, 1f);

        StringBuilder sb = new StringBuilder("S ");
        knightOnA.writeNetworkState(sb);
        a.send(sb.toString());
        String line = nextLine(b);
        assertTrue(line.startsWith("S "));
        knightOnB.applyNetworkState(line.split(" "), 1);
        assertEquals(85, knightOnB.getHealth());
        assertEquals(knightOnA.getX(), knightOnB.getX(), 0.001f);
        assertEquals(knightOnA.getAnimationSpritesheet(), knightOnB.getAnimationSpritesheet());

        // schade aan een remote speler wordt niet lokaal toegepast maar doorgestuurd
        RecordingRemote remote = new RecordingRemote();
        knightOnB.setRemoteControl(remote);
        knightOnB.takeDamage(20, Player.AttackType.HEAVY, -1f);
        assertEquals(85, knightOnB.getHealth());
        assertEquals("D 20 1 -1.0", remote.last);

        // en B -> A werkt ook
        b.send(remote.last);
        assertEquals("D 20 1 -1.0", nextLine(a));

        // B gaat weg: A krijgt PEER_LEFT
        b.close();
        assertEquals("PEER_LEFT", nextLine(a));
        assertEquals(NetClient.Status.PEER_LEFT, a.getStatus());
    }

    @Test
    void reportsFailureWhenServerIsDown() throws Exception {
        int port = server.getLocalPort();
        server.stop();
        a = new NetClient("localhost", port);
        a.connect();
        waitFor(() -> a.getStatus() == NetClient.Status.FAILED);
    }

    private static Player newPlayer(String type, float spawnX) {
        return new Player(new CharacterStats(type), spawnX, Input.Keys.A, Input.Keys.D, Input.Keys.W,
                Input.Keys.Q, Input.Keys.SHIFT_LEFT, Input.Keys.S,
                Input.Keys.SPACE, Input.Keys.B, Input.Keys.C, Input.Keys.V,
                Input.Keys.H, Input.Keys.X, Input.Keys.R, true);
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
