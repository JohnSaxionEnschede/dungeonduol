package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thema uit de Dungeon_Tileset_16x16: Frost Cavern, Overgrown Ruins en Volcanic Depths.
 * Elke map onder {@code tiles/} heeft dezelfde opbouw (tiles, platforms, objects, hazards, doors).
 * Texture-namen zijn "&lt;map&gt;_&lt;bestand&gt;", bv. "frost_crate".
 */
final class TilesetTheme extends LevelTheme {

    private enum Style { FROST, RUINS, VOLCANIC }

    /** Platform-plaatje voor een breedte van 1..4 tegels, met de eerste en laatste gevulde kolom. */
    private static final class Ledge {
        final String file;
        final int left;
        final int right;
        final int surfaceRow;

        Ledge(String file, int left, int right, int surfaceRow) {
            this.file = file;
            this.left = left;
            this.right = right;
            this.surfaceRow = surfaceRow;
        }
    }

    private static final float FRAME_TIME = 0.1f;
    private static final float BANNER_HEIGHT = 170f;

    private final Style style;
    private final String id;
    private final Map<String, String> textures = new LinkedHashMap<>();   // naam -> pad
    private final Map<String, String> sheets = new LinkedHashMap<>();
    private Ledge[] ledges;
    private String[] surfaceTiles;
    private String[] fillTiles;
    private String accentTile;               // zeldzaam blok diep in de grond
    private float[] waterfalls;
    private Color ceilingTint;
    private Color pillarTint;

    static TilesetTheme frost() {
        TilesetTheme t = new TilesetTheme(Style.FROST, "frost");
        t.backgroundTint = new Color(0.75f, 0.82f, 0.95f, 1f);
        t.backdropTint = new Color(0.65f, 0.75f, 0.9f, 1f);
        t.pillarTint = new Color(0.55f, 0.65f, 0.85f, 1f);
        t.ceilingTint = new Color(0.55f, 0.62f, 0.78f, 1f);
        t.particle = new Color(0.95f, 0.98f, 1f, 1f);
        t.particleAlternate = new Color(0.65f, 0.85f, 1f, 1f);
        t.particlesFall = true;
        t.surfaceTiles = new String[]{"r1c1", "r1c2", "r1c3", "r2c4"};
        t.fillTiles = new String[]{"r2c1", "r2c2", "r3c1", "r3c2", "r3c4", "r4c1"};
        t.accentTile = "r3c3";
        t.ledges = new Ledge[]{new Ledge("platform_03", 3, 13, 3), new Ledge("platform_04", 5, 28, 3),
                new Ledge("platform_02", 6, 43, 3), new Ledge("platform_01", 5, 59, 3)};
        t.objects("barrel_snow", "chest", "crate", "crystal", "lantern", "pillar", "rocks", "sack");
        t.texture("ice_spikes", "hazards");
        t.texture("icicles", "hazards");
        for (String part : new String[]{"top", "mid"}) {
            t.textures.put("frost_fall_" + part, "tiles/animations/frozen_waterfall_" + part + ".png");
        }
        t.waterfalls = new float[]{1100f, 3900f, 6600f};
        return t;
    }

    static TilesetTheme ruins() {
        TilesetTheme t = new TilesetTheme(Style.RUINS, "ruins");
        t.backgroundTint = new Color(0.8f, 0.88f, 0.82f, 1f);
        t.backdropTint = new Color(0.55f, 0.68f, 0.62f, 1f);
        t.pillarTint = new Color(0.5f, 0.65f, 0.58f, 1f);
        t.ceilingTint = new Color(0.45f, 0.55f, 0.48f, 1f);
        t.particle = new Color(0.8f, 0.95f, 0.4f, 1f);
        t.particleAlternate = new Color(1f, 0.75f, 0.85f, 1f);
        t.surfaceTiles = new String[]{"r2c2", "r2c3", "r2c4", "r3c3"};
        t.fillTiles = new String[]{"r1c1", "r1c2", "r1c3", "r2c1", "r3c1", "r4c1"};
        t.accentTile = "r3c2";
        t.ledges = new Ledge[]{new Ledge("platform_03", 2, 13, 3), new Ledge("platform_04", 5, 26, 3),
                new Ledge("platform_02", 6, 43, 3), new Ledge("platform_01", 5, 59, 3)};
        t.objects("barrel", "barrel_2", "chest", "chest_gold", "crates", "flower_bush", "flowers", "pillar", "rocks_mossy", "statue_hooded");
        t.texture("banner", "objects");
        t.sheet("fall_top", "waterfall_top");
        t.sheet("fall_mid", "waterfall_fall_mid");
        t.texture("thorns_a", "hazards");
        t.texture("thorns_b", "hazards");
        t.waterfalls = new float[]{1650f, 3700f, 6450f};
        return t;
    }

    static TilesetTheme volcanic() {
        TilesetTheme t = new TilesetTheme(Style.VOLCANIC, "volcanic");
        t.backgroundTint = new Color(0.9f, 0.8f, 0.8f, 1f);
        t.backdropTint = new Color(0.8f, 0.65f, 0.65f, 1f);
        t.pillarTint = new Color(0.75f, 0.65f, 0.65f, 1f);
        t.ceilingTint = new Color(0.6f, 0.5f, 0.55f, 1f);
        t.particle = new Color(1f, 0.55f, 0.15f, 1f);
        t.particleAlternate = new Color(1f, 0.85f, 0.3f, 1f);
        t.surfaceTiles = new String[]{"r1c1", "r1c2", "r1c3", "r2c1"};
        t.fillTiles = new String[]{"r1c1", "r1c2", "r1c3", "r2c2", "r4c1"};
        t.accentTile = "r3c2";
        t.ledges = new Ledge[]{new Ledge("platform_03", 3, 13, 3), new Ledge("platform_04", 5, 27, 3),
                new Ledge("platform_02", 5, 43, 3), new Ledge("platform_01", 5, 60, 2)};
        t.objects("barrel", "brazier", "chest", "crate", "crystals_rocks");
        t.texture("banner", "objects");
        t.texture("chain_short", "objects");
        t.sheet("fall_top", "lava_top");
        t.sheet("fall_mid", "lava_fall_mid");
        t.sheet("lava", "lava_flow_surface");
        t.waterfalls = new float[]{1300f, 3650f, 6050f, 7600f};
        return t;
    }

    private TilesetTheme(Style style, String id) {
        this.style = style;
        this.id = id;
        gateClosed = id + "_arch_gate";
        gateOpen = id + "_arch_open";
        gateWidth = 32;
        gateHeight = 32;
        gateBottomEmpty = style == Style.VOLCANIC ? 2 : 3;
    }

    private void texture(String file, String folder) {
        textures.put(id + "_" + file, "tiles/" + id + "/" + folder + "/" + file + ".png");
    }

    private void sheet(String name, String file) {
        sheets.put(id + "_" + name, "tiles/animations/" + file + ".png");
    }

    private void objects(String... files) {
        for (String file : files) {
            texture(file, "objects");
        }
    }

    @Override
    void load() {
        for (String[] tiles : new String[][]{surfaceTiles, fillTiles, {accentTile}}) {
            for (String tile : tiles) {
                textures.put(id + "_" + tile, "tiles/" + id + "/tiles/tile_" + tile + ".png");
            }
        }
        for (Ledge ledge : ledges) {
            texture(ledge.file, "platforms");
        }
        texture("arch_gate", "doors");
        texture("arch_open", "doors");
        textures.forEach(this::addPixelTexture);
        sheets.forEach((name, path) -> GameApp.addSpriteSheet(name, path, 16, 16));
    }

    @Override
    void dispose() {
        textures.keySet().forEach(GameApp::disposeTexture);
        sheets.keySet().forEach(GameApp::disposeSpritesheet);
    }

    @Override
    float pillarHalfWidth() {
        return switch (style) {
            case FROST -> 44f;       // pilaar van 11 pixels, 8x
            case RUINS -> 34f;       // pilaar van 11 pixels, 6x
            case VOLCANIC -> 24f;    // ketting met vaandel
        };
    }

    private static boolean visible(float x, float viewLeft, float viewRight) {
        return x > viewLeft - 200f && x < viewRight + 200f;
    }

    /** Teken een object gecentreerd op x, met de onderkant van het plaatje op y. */
    private void drawObject(String file, float x, float y, int width, int height, float scale) {
        GameApp.drawTexture(id + "_" + file, x - width * scale / 2f, y, width * scale, height * scale);
    }

    @Override
    void drawBackdrop(DungeonLevelScreen level, float[] pillars, float viewLeft, float viewRight, float time) {
        GameApp.getSpriteBatch().setColor(backdropTint.r, backdropTint.g, backdropTint.b, 0.7f);
        for (float wanted : waterfalls) {
            float x = level.flatSpot(wanted, 0f, 2 * TILE);
            if (!Float.isNaN(x) && visible(x, viewLeft, viewRight)) {
                float top = Math.max(level.ceilingBottom(x), level.ceilingBottom(x + TILE));
                drawWaterfall(x, level.groundAt(x), top, time);
            }
        }
        GameApp.getSpriteBatch().setColor(pillarTint);
        for (float x : pillars) {
            if (!visible(x, viewLeft, viewRight)) {
                continue;
            }
            float ground = level.groundAt(x);
            switch (style) {
                case FROST -> drawObject("pillar", x, ground - 8f, 32, 32, 8f);     // rafelige onderste rij weg
                case RUINS -> drawObject("pillar", x, ground - 3 * 6f, 32, 48, 6f);
                case VOLCANIC -> {
                    // ketting van het plafond tot op het vaandel
                    float bannerTop = ground + BANNER_HEIGHT + 84f;
                    for (float y = level.ceilingBottom(x) - 45f; y + 42f > bannerTop; y -= 33f) {
                        drawObject("chain_short", x, y, 16, 16, 3f);
                    }
                }
            }
        }
    }

    /** Twee tegels brede (bevroren) water- of lavaval van het plafond tot de grond. */
    private void drawWaterfall(float x, float ground, float top, float time) {
        int frame = (int) (time / FRAME_TIME) % 8;
        for (float y = ground; y < top; y += TILE) {
            String part = y + TILE >= top ? "top" : "mid";
            for (int i = 0; i < 2; i++) {
                if (style == Style.FROST) {
                    GameApp.drawTexture("frost_fall_" + part, x + i * TILE, y, TILE, TILE);
                } else {
                    GameApp.drawSpritesheetFrame(id + "_fall_" + part, 0, frame, x + i * TILE, y, TILE, TILE);
                }
            }
        }
    }

    @Override
    void drawPillarLights(DungeonLevelScreen level, float[] pillars, float viewLeft, float viewRight,
                          float time) {
        GameApp.getSpriteBatch().setColor(Color.WHITE);
        for (float x : pillars) {
            if (!visible(x, viewLeft, viewRight)) {
                continue;
            }
            float ground = level.groundAt(x);
            switch (style) {
                case FROST -> drawObject("lantern", x, ground + 148f, 32, 32, 3f);     // bovenop de pilaar
                case RUINS -> drawObject("banner", x, ground + 70f, 32, 32, 3f);       // op de pilaar
                case VOLCANIC -> drawObject("banner", x, ground + BANNER_HEIGHT, 32, 32, 3f);
            }
        }
    }

    @Override
    void drawGroundColumn(int[] heights, int column, float time) {
        int height = heights[column];
        float x = column * TILE;
        // diepe lagen worden steeds donkerder
        for (int row = 0; row < height - 1; row++) {
            float shade = 0.5f + 0.4f * row / Math.max(1, height - 1);
            GameApp.getSpriteBatch().setColor(shade, shade, shade, 1f);
            int h = DungeonLevelScreen.hash(column, row);
            String tile = h % 29 == 0 ? accentTile : fillTiles[h % fillTiles.length];
            GameApp.drawTexture(id + "_" + tile, x, row * TILE, TILE, TILE);
        }
        GameApp.getSpriteBatch().setColor(Color.WHITE);
        String top = surfaceTiles[DungeonLevelScreen.hash(column, 7) % surfaceTiles.length];
        GameApp.drawTexture(id + "_" + top, x, (height - 1) * TILE, TILE, TILE);

        if (height == DungeonLevelScreen.PIT_HEIGHT) {
            drawHazard(heights, column, time);
        } else if (style == Style.RUINS && DungeonLevelScreen.hash(column, 3) % 7 == 0
                && column + 1 < heights.length && heights[column + 1] == height) {
            drawDetail(column, x, height * TILE);
        }
    }

    /** IJspegels, doornen of lava op de bodem van een kuil. */
    private void drawHazard(int[] heights, int column, float time) {
        float x = column * TILE;
        float y = heights[column] * TILE;
        if (style == Style.VOLCANIC) {
            // alleen lava: die is zelf al het gevaar
            int frame = (int) (time / FRAME_TIME) % 8;
            GameApp.drawSpritesheetFrame("volcanic_lava", 0, frame, x, y - TILE, TILE, TILE);
            return;
        }
        // de plaatjes zijn 2 tegels breed: niet over de rand van de kuil tekenen
        boolean pitContinues = column + 1 < heights.length && heights[column + 1] == DungeonLevelScreen.PIT_HEIGHT;
        if (!pitContinues) {
            return;
        }
        switch (style) {
            case FROST -> GameApp.drawTexture("frost_ice_spikes", x, y - 3 * PIXEL, 2 * TILE, TILE);
            case RUINS -> GameApp.drawTexture(column % 2 == 0 ? "ruins_thorns_a" : "ruins_thorns_b",
                    x, y - 2 * PIXEL, 2 * TILE, 2 * TILE);
            default -> { }
        }
    }

    /** Bloemetjes op de grond. */
    private void drawDetail(int column, float x, float ground) {
        float offset = DungeonLevelScreen.hash(column, 9) % 16;
        GameApp.drawTexture("ruins_flowers", x + offset, ground - 2 * 2f, 64f, 64f);
    }

    @Override
    float[] platformBounds(int tiles) {
        Ledge ledge = ledges[tiles - 1];
        return new float[]{ledge.left * PIXEL, (ledge.right - ledge.left) * PIXEL};
    }

    @Override
    void drawPlatform(float x, int tiles, float surface) {
        Ledge ledge = ledges[tiles - 1];
        String name = id + "_" + ledge.file;
        float width = GameApp.getTextureWidth(name) * PIXEL;
        float height = GameApp.getTextureHeight(name) * PIXEL;
        GameApp.drawTexture(name, x, surface - height + ledge.surfaceRow * PIXEL, width, height);
    }

    @Override
    void drawCeilingColumn(int column, int thickness, float bottom) {
        float x = column * TILE;
        GameApp.getSpriteBatch().setColor(ceilingTint);
        for (int row = 0; row < thickness; row++) {
            String tile = fillTiles[DungeonLevelScreen.hash(column, 13 + row) % fillTiles.length];
            GameApp.drawTexture(id + "_" + tile, x, bottom + row * TILE, TILE, TILE);
        }
        GameApp.getSpriteBatch().setColor(Color.WHITE);
        // bovenste 11 rijen van het plaatje zijn leeg; x - 8 houdt de ijspegels binnen hun eigen kolom
        if (style == Style.FROST && DungeonLevelScreen.hash(column, 11) % 6 == 0) {
            GameApp.drawTexture("frost_icicles", x - 8f, bottom - 21 * 2f, 64f, 64f);
        }
    }
}
