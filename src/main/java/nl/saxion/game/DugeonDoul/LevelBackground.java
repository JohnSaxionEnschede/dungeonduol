package nl.saxion.game.DugeonDoul;

import nl.saxion.gameapp.GameApp;

/**
 * Eén doorlopend achtergrondplaatje voor een heel level (geen herhaling).
 * <p>
 * Het plaatje wordt zo groot gemaakt dat het van {@code bottomY} tot de bovenkant van het scherm loopt.
 * Daarna schuift het langzamer mee dan de wereld (parallax): aan het begin van het level zie je
 * de linkerkant van het plaatje, aan het eind precies de rechterkant.
 */
public final class LevelBackground {
    private LevelBackground() {
    }

    /**
     * @param texture     naam van de texture (bv. "lvlBackground")
     * @param viewLeft    linkerkant van de camera in de wereld
     * @param levelWidth  breedte van het hele level
     * @param bottomY     onderkant van het plaatje in de wereld
     * @param viewWidth   breedte van het beeld
     * @param viewHeight  hoogte van het beeld
     */
    public static void draw(String texture, float viewLeft, float levelWidth, float bottomY,
                            float viewWidth, float viewHeight) {
        float height = viewHeight - bottomY;
        float width = height * GameApp.getTextureWidth(texture) / GameApp.getTextureHeight(texture);
        if (width < viewWidth) {
            // te smal voor het beeld: breder maken (dan wordt het iets hoger, bovenkant valt weg)
            height *= viewWidth / width;
            width = viewWidth;
        }
        float scrollRange = Math.max(1f, levelWidth - viewWidth);
        float progress = Math.max(0f, Math.min(1f, viewLeft / scrollRange));
        float x = viewLeft - progress * (width - viewWidth);
        GameApp.drawTexture(texture, x, bottomY, width, height);
    }
}
