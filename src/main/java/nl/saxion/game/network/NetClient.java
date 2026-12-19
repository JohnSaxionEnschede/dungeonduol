package nl.saxion.game.network;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * TCP-verbinding met de DungeonDuol-server.
 *
 * Verbinden en lezen gebeurt op een eigen thread, zodat de game nooit hangt.
 * De game haalt in render() de binnengekomen regels op met {@link #poll()}.
 * WELCOME (je slot en de lobbycode) en weigeringen (FULL, NOLOBBY, LOBBYFULL) verwerkt
 * deze klasse zelf; alle andere regels, en ook WELCOME, komen in de inbox.
 * Zie DungeonServer voor alle berichten.
 */
public class NetClient {
    public enum Status { CONNECTING, CONNECTED, FAILED, CLOSED }

    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final long PING_INTERVAL_MS = 2000;

    private final String host;
    private final int port;
    private final ConcurrentLinkedQueue<String> inbox = new ConcurrentLinkedQueue<>();

    private volatile Status status = Status.CONNECTING;
    private volatile String error = "";
    private volatile int slot;
    private volatile String lobbyCode = "";
    private String firstMessage;   // HOST of JOIN <code>
    private volatile Socket socket;
    private BufferedWriter out;

    public NetClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    /** Verbind en maak een nieuwe lobby. De code staat daarna in {@link #getLobbyCode()}. */
    public void host() {
        connect("HOST");
    }

    /** Verbind en ga naar de lobby met deze code. */
    public void join(String code) {
        connect("JOIN " + code);
    }

    /** Start met verbinden op de achtergrond. */
    private void connect(String firstMessage) {
        this.firstMessage = firstMessage;
        Thread thread = new Thread(this::run, "dungeonduol-net");
        thread.setDaemon(true);
        thread.start();
    }

    private void run() {
        try {
            Socket s = new Socket();
            s.setTcpNoDelay(true);
            s.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            synchronized (this) {
                socket = s;
                out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
            }
            send(firstMessage);   // als eerste: zonder HOST of JOIN zit je in geen enkele lobby
            startPinger();
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = in.readLine()) != null) {
                handleLine(line);
            }
            if (status != Status.CLOSED) {
                fail("server heeft de verbinding verbroken");
            }
        } catch (IOException e) {
            if (status != Status.CLOSED) {
                fail(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            }
        }
    }

    private void handleLine(String line) {
        if (line.startsWith("WELCOME ")) {
            String[] parts = line.split(" ");
            slot = Integer.parseInt(parts[1]);
            lobbyCode = parts.length > 2 ? parts[2] : "";
            status = Status.CONNECTED;
            inbox.add(line);   // ook naar de lobby: na BENCHED begint een nieuwe lobby
        } else if (line.equals("FULL")) {
            fail("server is vol");
        } else if (line.equals("NOLOBBY")) {
            fail("deze lobbycode bestaat niet (of het spel is al begonnen)");
        } else if (line.equals("LOBBYFULL")) {
            fail("deze lobby is vol");
        } else {
            inbox.add(line);
        }
    }

    private void startPinger() {
        Thread pinger = new Thread(() -> {
            while (status != Status.CLOSED && status != Status.FAILED) {
                send("PING");
                try {
                    Thread.sleep(PING_INTERVAL_MS);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "dungeonduol-ping");
        pinger.setDaemon(true);
        pinger.start();
    }

    private synchronized void fail(String message) {
        if (status == Status.FAILED || status == Status.CLOSED) {
            return;   // de eerste fout is de echte; daarna volgt altijd nog "socket closed"
        }
        error = message;
        status = Status.FAILED;
        closeSocket();
    }

    /** Stuur één bericht (één regel) naar de server (en zo naar de andere spelers). */
    public synchronized void send(String line) {
        if (out == null) {
            return;
        }
        try {
            out.write(line);
            out.write('\n');
            out.flush();
        } catch (IOException e) {
            fail(e.getMessage());
        }
    }

    /** Volgende binnengekomen regel, of null als er niets is. */
    public String poll() {
        return inbox.poll();
    }

    public void close() {
        status = Status.CLOSED;
        closeSocket();
    }

    private synchronized void closeSocket() {
        out = null;
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    public Status getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    /** Jouw plek in de lobby: 1 t/m 4. 0 als nog niet bekend. */
    public int getSlot() {
        return slot;
    }

    /** De code waarmee anderen in jouw lobby komen. Leeg als nog niet bekend. */
    public String getLobbyCode() {
        return lobbyCode;
    }

    public String getAddress() {
        return host + ":" + port;
    }
}
