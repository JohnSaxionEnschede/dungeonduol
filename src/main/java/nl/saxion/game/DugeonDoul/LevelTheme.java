package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import nl.saxion.gameapp.GameApp;

import java.util.HashMap;
import java.util.Map;

/** Het uiterlijk van een level: plaatjes, kleuren en hoe grond, platforms en plafond getekend worden. */
abstract class LevelTheme {
    static final float TILE = DungeonLevelScreen.TILE;
    static final float PIXEL = DungeonLevelScreen.PIXEL;

    Color backgroundTint = Color.WHITE;
    Color backdropTint = Color.WHITE;

    /** Zwevende deeltjes (glinsters, sneeuw, pollen, vonken). */
    Color particle = Color.WHITE;
    Color particleAlternate = Color.WHITE;
    boolean particlesFall;

    /** De poort: texture-namen en maten in pixels van het plaatje. */
    String gateClosed;
    String gateOpen;
    int gateWidth;
    int gateHeight;
    int gateBottomEmpty;

    abstract void load();

    abstract void dispose();

    /** Zichtbaar deel per plaatje: {eerste kolom, kolom erna, lege rijen onderaan}. */
    private final Map<String, int[]> bounds = new HashMap<>();

    int[] bounds(String texture) {
        return bounds.get(texture);
    }

    /** Halve breedte van het grootste ding dat op een pilaarplek staat. */
    abstract float pillarHalfWidth();

    /** Grote dingen achter het level (pilaren, watervallen). */
    abstract void drawBackdrop(DungeonLevelScreen level, float[] pillars, float viewLeft, float viewRight,
                               float time);

    /** Fakkels, lantaarns of vaandels bij de pilaren. */
    abstract void drawPillarLights(DungeonLevelScreen level, float[] pillars, float viewLeft, float viewRight,
                                   float time);

    abstract void drawGroundColumn(int[] heights, int column, float time);

    /** @return {verschuiving t.o.v. x, breedte} van het stuk waar je op kunt staan */
    abstract float[] platformBounds(int tiles);

    abstract void drawPlatform(float x, int tiles, float surface);

    abstract void drawCeilingColumn(int column, int thickness, float bottom);

    void addPixelTexture(String name, String path) {
        GameApp.addTexture(name, path, Texture.TextureFilter.Nearest);
        bounds.put(name, measure(path));
    }

    private static int[] measure(String path) {
        Pixmap image = new Pixmap(Gdx.files.internal(path));
        int left = image.getWidth();
        int right = 0;
        int bottom = 0;
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                if ((image.getPixel(x, y) & 0xff) > 40) {      // alpha; y = 0 is bovenaan
                    left = Math.min(left, x);
                    right = Math.max(right, x + 1);
                    bottom = Math.max(bottom, y + 1);
                }
            }
        }
        int empty = image.getHeight() - bottom;
        image.dispose();
        return new int[]{left, right, empty};
    }
}
