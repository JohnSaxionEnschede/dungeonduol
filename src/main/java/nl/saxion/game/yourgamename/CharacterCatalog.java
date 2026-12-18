package nl.saxion.game.yourgamename;

import java.util.List;

/**
 * Alle karakters op het karakterscherm (online), in deze volgorde: 3 rijen van 3.
 * Het nummer in deze lijst is wat over het netwerk gaat ("PICK 1" = archer).
 *
 * Een nieuw karakter toevoegen:
 *   1. vervang één van de COMING SOON-regels door het nieuwe karakter
 *   2. voeg het type toe aan CharacterStats en CharacterAnimator
 *   3. laad de spritesheets in PlayerAssets
 * Laat de volgorde van bestaande karakters hetzelfde.
 */
public final class CharacterCatalog {
    /** type = null betekent: nog niet speelbaar (coming soon). */
    public record Entry(String type, String name, String idleSheet, int idleFrames) {
        public boolean isAvailable() {
            return type != null;
        }
    }

    private static final Entry COMING_SOON = new Entry(null, "COMING SOON", null, 0);

    public static final List<Entry> ALL = List.of(
            new Entry("knight", "KNIGHT", "knightIdle", 6),
            new Entry("archer", "ARCHER", "archerIdle", 6),
            COMING_SOON,
            COMING_SOON,
            COMING_SOON,
            COMING_SOON,
            COMING_SOON,
            COMING_SOON,
            COMING_SOON
    );

    private CharacterCatalog() {
    }

    public static Entry get(int index) {
        return index >= 0 && index < ALL.size() ? ALL.get(index) : COMING_SOON;
    }

    public static int size() {
        return ALL.size();
    }
}
