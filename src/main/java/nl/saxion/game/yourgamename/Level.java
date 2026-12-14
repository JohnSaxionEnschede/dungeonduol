package nl.saxion.game.yourgamename;

/** The level layout and its collision. All platforms can be jumped through from below. */
final class Level {
    static final float WIDTH = 5000f;
    static final float TILE = 48f;
    static final float GROUND_Y = 144f;
    static final float PIT_START = 40 * TILE;
    static final float PIT_END = 52 * TILE;

    // {left column, surface height, width}, all in tiles. The floor is height 3.
    // Jumps reach about 3 tiles, so each step up is only 2.
    static final int[][] PLATFORMS = {
            {12, 5, 3}, {17, 7, 3}, {22, 9, 9}, {33, 7, 3},              // broken stairs
            {42, 5, 3}, {48, 5, 3},                                      // over the spikes
            {56, 5, 4}, {62, 7, 6}, {70, 9, 4}, {70, 5, 3}, {76, 7, 4},  // crystal cavern
            {82, 5, 4}, {97, 5, 4}                                       // arena
    };

    /** Height of the surface the feet crossed (or rest on) this frame, or NaN if none. */
    static float surfaceBetween(float previousFeetY, float feetY, float x) {
        float left = x - 8f;
        float right = x + 8f;
        float best = Float.NaN;
        boolean overPit = left >= PIT_START && right <= PIT_END;
        if (!overPit && previousFeetY >= GROUND_Y && feetY <= GROUND_Y) {
            best = GROUND_Y;
        }
        for (int[] p : PLATFORMS) {
            float top = p[1] * TILE;
            // the art is slightly rounded at both ends, hence the 6
            if (previousFeetY >= top && feetY <= top
                    && right > p[0] * TILE + 6f && left < (p[0] + p[2]) * TILE - 6f
                    && (Float.isNaN(best) || top > best)) {
                best = top;
            }
        }
        return best;
    }

    /** Put a fallen player back on the side of the pit they came from. */
    static float pitRespawnX(float lastGroundX) {
        return lastGroundX < PIT_START ? PIT_START - 60f : PIT_END + 60f;
    }
}
