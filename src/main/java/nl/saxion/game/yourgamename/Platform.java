package nl.saxion.game.yourgamename;

/** Een platform waar spelers op kunnen staan (van onderen kun je erdoorheen springen). */
public final class Platform {
    public final float x;
    public final float y;       // bovenkant: hier staan de voeten
    public final float width;

    public Platform(float x, float y, float width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }
}
