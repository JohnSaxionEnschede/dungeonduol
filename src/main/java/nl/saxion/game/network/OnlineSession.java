package nl.saxion.game.network;

/**
 * Een lopend online potje: de verbinding, jouw spelernummer en wie welk karakter speelt.
 * Blijft bestaan van level naar level; {@link #end()} sluit het af (terug naar het menu of de lobby).
 */
public final class OnlineSession {
    public static final int MAX_PLAYERS = 4;

    private static OnlineSession current;

    public final NetClient net;
    public final int mySlot;
    /** roster[slot - 1] = gekozen karakter (index in CharacterCatalog), of -1 als dat slot niet meedoet. */
    public final int[] roster;

    private OnlineSession(NetClient net, int mySlot, int[] roster) {
        this.net = net;
        this.mySlot = mySlot;
        this.roster = roster.clone();
    }

    public static void start(NetClient net, int mySlot, int[] roster) {
        end();
        current = new OnlineSession(net, mySlot, roster);
    }

    /** null = offline. */
    public static OnlineSession current() {
        return current;
    }

    public static void end() {
        if (current != null) {
            current.net.close();
            current = null;
        }
    }
}
