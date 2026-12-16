package nl.saxion.game.network;

/**
 * Hier staat op één plek naar welke server de game verbindt.
 *
 * Lokaal testen zonder deze code te veranderen kan met:
 *   java -Ddungeonduol.host=localhost -jar ...
 * of met de omgevingsvariabele DUNGEONDUOL_HOST=localhost.
 */
public final class NetConfig {
    /** Adres van de DungeonDuol-server. Zet op "localhost" om lokaal te testen. */
    public static final String DEFAULT_HOST = "85.10.147.114";
    /** Poort van de server (TCP). */
    public static final int DEFAULT_PORT = 24556;

    private NetConfig() {
    }

    public static String host() {
        String value = System.getProperty("dungeonduol.host", System.getenv("DUNGEONDUOL_HOST"));
        return value == null || value.isBlank() ? DEFAULT_HOST : value.trim();
    }

    public static int port() {
        String value = System.getProperty("dungeonduol.port", System.getenv("DUNGEONDUOL_PORT"));
        if (value == null || value.isBlank()) {
            return DEFAULT_PORT;
        }
        return Integer.parseInt(value.trim());
    }
}
