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
import java.security.SecureRandom;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Server voor DungeonDuol (tot 4 spelers per spel).
 *
 * Een client maakt zelf een "kamer" (lobby) aan (HOST) of gaat met een lobbycode naar die
 * van een ander (JOIN). Een lobby heeft maximaal 4 plekken (slot 1 t/m 4).
 * In de lobby kiest elke speler een karakter; twee spelers kunnen niet hetzelfde
 * karakter hebben. De speler met het laagste slotnummer is de host en start het spel.
 * Tijdens het spel stuurt de server elk bericht van een speler door naar de anderen,
 * met het slot van de afzender ervoor: "@2 S ...". De spelregels kent de server niet.
 *
 * Berichten van een client die de server zelf afhandelt:
 *   PING            verbinding openhouden
 *   HOST            maak een nieuwe lobby met een eigen code
 *   JOIN <code>     ga naar de lobby met deze code
 *   PICK <n>        kies karakter n (0..8)
 *   UNPICK          keuze ongedaan maken
 *   START           (alleen de host) begin het spel
 *
 * Berichten van de server:
 *   WELCOME <slot> <code>   je zit in de lobby met deze code, op dit slot
 *   NOLOBBY                 die code bestaat niet, of dat spel is al begonnen
 *   LOBBYFULL               er zitten al 4 spelers in die lobby
 *   JOIN <slot>             er is een speler bij gekomen
 *   LEAVE <slot>            een speler is weg
 *   PICKED <slot> <n>       speler koos karakter n
 *   UNPICKED <slot>         speler heeft geen karakter meer
 *   DENIED <n>              dat karakter is al gekozen (of bestaat niet)
 *   START <slot>:<n> ...    het spel begint met deze spelers en karakters
 *   BENCHED                 het spel begon zonder jou (je had niets gekozen);
 *                           daarna volgt een WELCOME van een nieuwe lobby
 *   FULL                    de server zit vol
 *   @<slot> <bericht>       doorgestuurd bericht van een andere speler
 */
public final class DungeonServer {
    public static final int DEFAULT_PORT = 24556;
    public static final int MAX_PLAYERS = 4;
    public static final int MIN_PLAYERS_TO_START = 2;
    public static final int CHARACTER_COUNT = 9;
    public static final int CODE_LENGTH = 4;
    /** Zonder 0/O en 1/I/L: die lijken te veel op elkaar als je een code overtypt. */
    static final String CODE_CHARACTERS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    static final int MAX_CLIENTS = 64;
    static final int MAX_LINE_LENGTH = 16 * 1024;
    static final int READ_TIMEOUT_MS = 15_000;

    private final int port;
    private final List<Room> rooms = new ArrayList<>();   // ook het slot voor alle kamer-gegevens
    private final SecureRandom random = new SecureRandom();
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

        // de client zit nog in geen enkele lobby: eerst komt HOST of JOIN <code>
        try {
            String line;
            while ((line = readLine(client.in)) != null) {
                handleLine(client, line);
            }
        } catch (SocketTimeoutException e) {
            log(client.name() + " reageert niet meer");
        } catch (IOException e) {
            // verbinding verbroken
        } finally {
            synchronized (rooms) {
                leaveRoom(client);
            }
            client.close();
            clientCount.decrementAndGet();
        }
    }

    private void handleLine(Client client, String line) {
        if (line.isEmpty() || line.equals("PING")) {
            return;
        }
        List<Client> relayTo = new ArrayList<>();
        String relayed;
        synchronized (rooms) {
            Room room = client.room;
            if (line.equals("HOST")) {
                if (room == null) {
                    joinRoom(client, newRoom());
                }
                return;
            }
            if (line.startsWith("JOIN ")) {
                if (room == null) {
                    joinByCode(client, line.substring(5).trim());
                }
                return;
            }
            if (room == null) {
                return;
            }
            if (line.startsWith("PICK ")) {
                pick(room, client, line.substring(5).trim());
                return;
            }
            if (line.equals("UNPICK")) {
                if (!room.inGame && room.picks[client.slot - 1] >= 0) {
                    room.picks[client.slot - 1] = -1;
                    room.sendToAll("UNPICKED " + client.slot);
                }
                return;
            }
            if (line.equals("START")) {
                start(room, client);
                return;
            }
            // alle andere berichten: door naar de andere spelers in dezelfde kamer
            relayed = "@" + client.slot + " " + line;
            for (Client other : room.clients) {
                if (other != null && other != client) {
                    relayTo.add(other);
                }
            }
        }
        // buiten het slot versturen: een trage speler houdt zo de rest niet op
        for (Client other : relayTo) {
            other.send(relayed);
        }
    }

    private void pick(Room room, Client client, String value) {
        int character;
        try {
            character = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            client.send("DENIED " + value);
            return;
        }
        boolean taken = false;
        for (int i = 0; i < MAX_PLAYERS; i++) {
            if (i != client.slot - 1 && room.clients[i] != null && room.picks[i] == character) {
                taken = true;
            }
        }
        if (room.inGame || taken || character < 0 || character >= CHARACTER_COUNT) {
            client.send("DENIED " + character);
            return;
        }
        room.picks[client.slot - 1] = character;
        room.sendToAll("PICKED " + client.slot + " " + character);
    }

    private void start(Room room, Client client) {
        if (room.inGame || client.slot != room.hostSlot()) {
            return;
        }
        StringBuilder roster = new StringBuilder("START");
        int players = 0;
        for (int i = 0; i < MAX_PLAYERS; i++) {
            if (room.clients[i] != null && room.picks[i] >= 0) {
                roster.append(' ').append(i + 1).append(':').append(room.picks[i]);
                players++;
            }
        }
        if (players < MIN_PLAYERS_TO_START) {
            return;
        }
        room.inGame = true;
        List<Client> benched = new ArrayList<>();
        for (int i = 0; i < MAX_PLAYERS; i++) {
            Client member = room.clients[i];
            if (member == null) {
                continue;
            }
            if (room.picks[i] >= 0) {
                member.send(roster.toString());
            } else {
                benched.add(member);
            }
        }
        log("Spel gestart: " + roster);
        // wie niets koos, gaat (samen) naar een nieuwe lobby met een nieuwe code
        Room newLobby = benched.isEmpty() ? null : newRoom();
        for (Client member : benched) {
            room.clients[member.slot - 1] = null;
            room.sendToAll("LEAVE " + member.slot);
            member.send("BENCHED");
            joinRoom(member, newLobby);
        }
    }

    /** Alleen aanroepen met het slot op rooms. */
    private Room newRoom() {
        String code;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_CHARACTERS.charAt(random.nextInt(CODE_CHARACTERS.length())));
            }
            code = sb.toString();
        } while (findRoom(code) != null);   // elke code komt maar één keer voor
        Room room = new Room(code);
        rooms.add(room);
        return room;
    }

    /** Alleen aanroepen met het slot op rooms. */
    private Room findRoom(String code) {
        for (Room room : rooms) {
            if (room.code.equalsIgnoreCase(code)) {
                return room;
            }
        }
        return null;
    }

    /** Alleen aanroepen met het slot op rooms. */
    private void joinByCode(Client client, String code) {
        Room room = findRoom(code);
        if (room == null || room.inGame) {
            client.send("NOLOBBY");
        } else if (room.freeSlot() == 0) {
            client.send("LOBBYFULL");
        } else {
            joinRoom(client, room);
        }
    }

    /** Alleen aanroepen met het slot op rooms, voor een kamer met een vrije plek. */
    private void joinRoom(Client client, Room room) {
        int slot = room.freeSlot();
        client.slot = slot;
        client.room = room;
        room.picks[slot - 1] = -1;
        client.send("WELCOME " + slot + " " + room.code);
        for (int i = 0; i < MAX_PLAYERS; i++) {
            Client other = room.clients[i];
            if (other != null) {
                client.send("JOIN " + (i + 1));
                if (room.picks[i] >= 0) {
                    client.send("PICKED " + (i + 1) + " " + room.picks[i]);
                }
                other.send("JOIN " + slot);
            }
        }
        room.clients[slot - 1] = client;
        log(client.name() + " is speler " + slot + " in lobby " + room.code);
    }

    /** Alleen aanroepen met het slot op rooms. */
    private void leaveRoom(Client client) {
        Room room = client.room;
        if (room == null || room.clients[client.slot - 1] != client) {
            return;
        }
        room.clients[client.slot - 1] = null;
        room.picks[client.slot - 1] = -1;
        room.sendToAll("LEAVE " + client.slot);
        if (room.isEmpty()) {
            rooms.remove(room);
        }
        log(client.name() + " (speler " + client.slot + ") is weg");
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
        final String code;
        final Client[] clients = new Client[MAX_PLAYERS];
        final int[] picks = {-1, -1, -1, -1};
        boolean inGame;

        Room(String code) {
            this.code = code;
        }

        int freeSlot() {
            for (int i = 0; i < MAX_PLAYERS; i++) {
                if (clients[i] == null) {
                    return i + 1;
                }
            }
            return 0;
        }

        int hostSlot() {
            for (int i = 0; i < MAX_PLAYERS; i++) {
                if (clients[i] != null) {
                    return i + 1;
                }
            }
            return 0;
        }

        boolean isEmpty() {
            return hostSlot() == 0;
        }

        void sendToAll(String line) {
            for (Client client : clients) {
                if (client != null) {
                    client.send(line);
                }
            }
        }
    }

    private static final class Client {
        final Socket socket;
        final BufferedReader in;
        final BufferedWriter out;
        int slot;
        Room room;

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
