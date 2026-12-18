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
    void fourPlayersShareALobbyAndAFifthGetsANewOne() throws IOException {
        try (TestClient a = connect("WELCOME 1");
             TestClient b = connect("WELCOME 2");
             TestClient c = connect("WELCOME 3");
             TestClient d = connect("WELCOME 4");
             TestClient e = connect("WELCOME 1")) {
            assertEquals("JOIN 1", b.read());
            assertEquals("JOIN 1", c.read());
            assertEquals("JOIN 2", c.read());
            assertEquals("JOIN 2", a.read());
            assertEquals("JOIN 3", a.read());
            assertEquals("JOIN 4", a.read());
        }
    }

    @Test
    void sameCharacterCannotBePickedTwice() throws IOException {
        try (TestClient a = connect("WELCOME 1");
             TestClient b = connect("WELCOME 2")) {
            assertEquals("JOIN 1", b.read());
            assertEquals("JOIN 2", a.read());

            a.send("PICK 0");
            assertEquals("PICKED 1 0", a.read());
            assertEquals("PICKED 1 0", b.read());

            b.send("PICK 0");
            assertEquals("DENIED 0", b.read());
            b.send("PICK 9");
            assertEquals("DENIED 9", b.read());

            a.send("UNPICK");
            assertEquals("UNPICKED 1", a.read());
            assertEquals("UNPICKED 1", b.read());
            b.send("PICK 0");
            assertEquals("PICKED 2 0", b.read());
            assertEquals("PICKED 2 0", a.read());

            // een nieuwkomer krijgt de keuzes van de anderen te zien
            try (TestClient c = connect("WELCOME 3")) {
                assertEquals("JOIN 1", c.read());
                assertEquals("JOIN 2", c.read());
                assertEquals("PICKED 2 0", c.read());
            }
        }
    }

    @Test
    void hostStartsBenchesPlayersWithoutCharacterAndRelaysWithSender() throws IOException {
        try (TestClient a = connect("WELCOME 1");
             TestClient b = connect("WELCOME 2");
             TestClient c = connect("WELCOME 3")) {
            assertEquals("JOIN 1", b.read());
            assertEquals("JOIN 1", c.read());
            assertEquals("JOIN 2", c.read());
            assertEquals("JOIN 2", a.read());
            assertEquals("JOIN 3", a.read());
            assertEquals("JOIN 3", b.read());

            a.send("PICK 1");
            for (TestClient client : new TestClient[]{a, b, c}) {
                assertEquals("PICKED 1 1", client.read());
            }
            b.send("PICK 0");
            for (TestClient client : new TestClient[]{a, b, c}) {
                assertEquals("PICKED 2 0", client.read());
            }

            b.send("START");   // b is niet de host: wordt genegeerd
            a.send("START");
            assertEquals("START 1:1 2:0", a.read());
            assertEquals("START 1:1 2:0", b.read());
            assertEquals("BENCHED", c.read());
            assertEquals("WELCOME 1", c.read());   // nieuwe lobby
            assertEquals("LEAVE 3", a.read());
            assertEquals("LEAVE 3", b.read());

            a.send("PING");
            a.send("S 1 2 3");
            assertEquals("@1 S 1 2 3", b.read());
            b.send("D 1 15 0 1");
            assertEquals("@2 D 1 15 0 1", a.read());

            b.close();
            assertEquals("LEAVE 2", a.read());
        }
    }

    @Test
    void cannotStartAlone() throws IOException {
        try (TestClient a = connect("WELCOME 1")) {
            a.send("PICK 0");
            assertEquals("PICKED 1 0", a.read());
            a.send("START");
            a.send("PICK 1");
            assertEquals("PICKED 1 1", a.read());   // nog steeds in de lobby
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
