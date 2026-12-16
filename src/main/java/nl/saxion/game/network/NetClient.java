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
 * Berichten van de server zelf (WELCOME, PEER_JOINED, PEER_LEFT, FULL) verwerkt
 * deze klasse; alle andere regels komen van de andere speler.
 */
public class NetClient {
    public enum Status { CONNECTING, WAITING_FOR_PEER, READY, PEER_LEFT, FAILED, CLOSED }

    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final long PING_INTERVAL_MS = 2000;

    private final String host;
    private final int port;
    private final ConcurrentLinkedQueue<String> inbox = new ConcurrentLinkedQueue<>();

    private volatile Status status = Status.CONNECTING;
    private volatile String error = "";
    private volatile int slot;
    private volatile Socket socket;
    private BufferedWriter out;

    public NetClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    /** Start met verbinden op de achtergrond. */
    public void connect() {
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
            slot = Integer.parseInt(line.substring(8).trim());
            status = Status.WAITING_FOR_PEER;
        } else if (line.equals("PEER_JOINED")) {
            status = Status.READY;
            inbox.add(line);
        } else if (line.equals("PEER_LEFT")) {
            status = Status.PEER_LEFT;
            inbox.add(line);
        } else if (line.equals("FULL")) {
            fail("server is vol");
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

    private void fail(String message) {
        error = message;
        status = Status.FAILED;
        closeSocket();
    }

    /** Stuur één bericht (één regel) naar de andere speler. */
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

    /** 1 = knight (host, rekent de vijanden uit), 2 = archer. 0 als nog niet bekend. */
    public int getSlot() {
        return slot;
    }

    public boolean isHost() {
        return slot == 1;
    }

    public String getAddress() {
        return host + ":" + port;
    }
}
