package nl.saxion.dungeonduol.server;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Relay-server voor DungeonDuol.
 *
 * Elke client die verbindt komt in een "kamer" van twee spelers en krijgt een slot:
 * slot 1 = knight (en "host": die rekent de vijanden uit), slot 2 = archer.
 * Alles wat een client stuurt (één tekstregel per bericht) gaat ongewijzigd naar
 * de andere speler in dezelfde kamer. De server kent de spelregels dus niet.
 *
 * Berichten van de server zelf:
 *   WELCOME <slot>   je bent verbonden en speelt met dit slot
 *   PEER_JOINED      de andere speler is er
 *   PEER_LEFT        de andere speler is weg
 *   FULL             de server zit vol
 * Berichten van een client die de server niet doorstuurt:
 *   PING             houdt de verbinding open
 */
public final class DungeonServer {
    public static final int DEFAULT_PORT = 24556;
    static final int MAX_CLIENTS = 64;
    static final int MAX_LINE_LENGTH = 16 * 1024;
    static final int READ_TIMEOUT_MS = 15_000;

    private final int port;
    private final List<Room> rooms = new ArrayList<>();
    private final AtomicInteger clientCount = new AtomicInteger();
    private volatile ServerSocket serverSocket;

    public DungeonServer(int port) {
        this.port = port;
    }

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        } else if (System.getenv("DUNGEONDUOL_PORT") != null) {
            port = Integer.parseInt(System.getenv("DUNGEONDUOL_PORT"));
        }
        new DungeonServer(port).run();
    }

    /** Open de poort. Daarna kan {@link #acceptLoop()} (of {@link #run()}) beginnen. */
    public synchronized void bind() throws IOException {
        if (serverSocket != null) {
            return;
        }
        ServerSocket socket = new ServerSocket();
        socket.setReuseAddress(true);
        socket.bind(new InetSocketAddress(InetAddress.getByName("0.0.0.0"), port));
        serverSocket = socket;
        log("DungeonDuol server luistert op 0.0.0.0:" + socket.getLocalPort() + " (TCP)");
    }

    public int getLocalPort() {
        return serverSocket == null ? -1 : serverSocket.getLocalPort();
    }

    public void run() throws IOException {
        bind();
        acceptLoop();
    }

    public void acceptLoop() {
        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();
                Thread.ofVirtual().name("client-" + socket.getRemoteSocketAddress())
                        .start(() -> handleClient(socket));
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    log("Fout bij accept: " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        synchronized (rooms) {
            for (Room room : rooms) {
                for (Client client : room.clients) {
                    if (client != null) {
                        client.close();
                    }
                }
            }
            rooms.clear();
        }
    }

    private void handleClient(Socket socket) {
        Client client;
        try {
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(READ_TIMEOUT_MS);
            client = new Client(socket);
        } catch (IOException e) {
            closeQuietly(socket);
            return;
        }

        if (clientCount.incrementAndGet() > MAX_CLIENTS) {
            client.send("FULL");
            client.close();
            clientCount.decrementAndGet();
            return;
        }

        Room room = joinRoom(client);
        log(client.name() + " verbonden als speler " + client.slot);
        try {
            String line;
            while ((line = readLine(client.in)) != null) {
                if (line.isEmpty() || line.equals("PING")) {
                    continue;
                }
                Client other = room.other(client);
                if (other != null) {
                    other.send(line);
                }
            }
        } catch (SocketTimeoutException e) {
            log(client.name() + " reageert niet meer");
        } catch (IOException e) {
            // verbinding verbroken
        } finally {
            leaveRoom(room, client);
            client.close();
            clientCount.decrementAndGet();
            log(client.name() + " (speler " + client.slot + ") is weg");
        }
    }

    private Room joinRoom(Client client) {
        synchronized (rooms) {
            Room room = null;
            for (Room candidate : rooms) {
                if (candidate.freeSlot() > 0) {
                    room = candidate;
                    break;
                }
            }
            if (room == null) {
                room = new Room();
                rooms.add(room);
            }
            int slot = room.freeSlot();
            client.slot = slot;
            room.clients[slot - 1] = client;
            client.send("WELCOME " + slot);
            Client other = room.other(client);
            if (other != null) {
                other.send("PEER_JOINED");
                client.send("PEER_JOINED");
            }
            return room;
        }
    }

    private void leaveRoom(Room room, Client client) {
        synchronized (rooms) {
            if (room.clients[client.slot - 1] == client) {
                room.clients[client.slot - 1] = null;
            }
            Client other = room.other(client);
            if (other != null) {
                other.send("PEER_LEFT");
            } else {
                rooms.remove(room);
            }
        }
    }

    /** Leest één regel, maar weigert regels die te lang zijn. */
    private static String readLine(BufferedReader in) throws IOException {
        StringBuilder sb = new StringBuilder();
        while (true) {
            int c = in.read();
            if (c == -1) {
                return sb.isEmpty() ? null : sb.toString();
            }
            if (c == '\n') {
                return sb.toString();
            }
            if (c != '\r') {
                if (sb.length() >= MAX_LINE_LENGTH) {
                    throw new IOException("regel te lang");
                }
                sb.append((char) c);
            }
        }
    }

    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    static void log(String message) {
        System.out.println(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + " " + message);
    }

    private static final class Room {
        final Client[] clients = new Client[2];

        int freeSlot() {
            if (clients[0] == null) {
                return 1;
            }
            if (clients[1] == null) {
                return 2;
            }
            return 0;
        }

        Client other(Client client) {
            Client other = clients[client.slot == 1 ? 1 : 0];
            return other == client ? null : other;
        }
    }

    private static final class Client {
        final Socket socket;
        final BufferedReader in;
        final BufferedWriter out;
        int slot;

        Client(Socket socket) throws IOException {
            this.socket = socket;
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        String name() {
            return String.valueOf(socket.getRemoteSocketAddress());
        }

        synchronized void send(String line) {
            try {
                out.write(line);
                out.write('\n');
                out.flush();
            } catch (IOException e) {
                close();
            }
        }

        void close() {
            closeQuietly(socket);
        }
    }
}
