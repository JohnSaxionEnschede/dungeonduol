package nl.saxion.game.yourgamename;

/** Laat een titelbord van boven vallen met zwaartekracht en een kleine stuiter. */
final class MenuDrop {
    private static final float GRAVITY = 3200f;

    private float y;
    private float velocity;
    private boolean landed;

    void reset(float startY) {
        y = startY;
        velocity = 0f;
        landed = false;
    }

    /** @return true op het frame waarin het bord voor het eerst landt */
    boolean update(float delta, float targetY) {
        if (landed && velocity == 0f) {
            return false;
        }
        velocity -= GRAVITY * delta;
        y += velocity * delta;

        boolean justLanded = false;
        if (y <= targetY) {
            y = targetY;
            if (!landed) {
                landed = true;
                justLanded = true;
            }
            // kleine stuiter, daarna stil
            velocity = Math.abs(velocity) > 250f ? -velocity * 0.22f : 0f;
        }
        return justLanded;
    }

    float getY() {
        return y;
    }

    boolean isLanded() {
        return landed;
    }
}
