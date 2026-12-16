package nl.saxion.dungeonduol.server;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DungeonServerTest {
    private DungeonServer server;

    @BeforeEach
    void start() throws IOException {
        server = new DungeonServer(0);
        server.bind();
        Thread.ofVirtual().start(server::acceptLoop);
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void pairsTwoClientsAndRelaysMessages() throws IOException {
        try (TestClient a = connect("WELCOME 1");
             TestClient b = connect("WELCOME 2")) {
            assertEquals("PEER_JOINED", a.read());
            assertEquals("PEER_JOINED", b.read());

            a.send("PING");
            a.send("S 1 2 3");
            assertEquals("S 1 2 3", b.read());
            b.send("D 15 0 1");
            assertEquals("D 15 0 1", a.read());
        }
    }

    @Test
    void thirdClientGetsNewRoomAndLeaveIsReported() throws IOException {
        try (TestClient a = connect("WELCOME 1");
             TestClient b = connect("WELCOME 2");
             TestClient c = connect("WELCOME 1")) {
            assertEquals("PEER_JOINED", a.read());
            b.close();
            assertEquals("PEER_LEFT", a.read());

            // de lege plek wordt weer gevuld
            try (TestClient d = connect("WELCOME 2")) {
                assertEquals("PEER_JOINED", a.read());
            }
        }
    }

    /** Verbind en wacht op WELCOME, zodat de volgorde van de slots vastligt. */
    private TestClient connect(String expectedWelcome) throws IOException {
        TestClient client = new TestClient(server.getLocalPort());
        assertEquals(expectedWelcome, client.read());
        return client;
    }

    private static final class TestClient implements AutoCloseable {
        private final Socket socket;
        private final BufferedReader in;
        private final PrintWriter out;

        TestClient(int port) throws IOException {
            socket = new Socket("localhost", port);
            socket.setSoTimeout(5000);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        }

        String read() throws IOException {
            return in.readLine();
        }

        void send(String line) {
            out.println(line);
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
