package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.graphics.Color;
import nl.saxion.gameapp.GameApp;

/** Crystal Dungeon (level 1). */
final class CrystalTheme extends LevelTheme {
    private static final Color PILLAR_TINT = new Color(0.55f, 0.58f, 0.75f, 1f);
    private static final Color CEILING_TINT = new Color(0.42f, 0.44f, 0.6f, 1f);

    private static final String[] CRYSTAL_OBJECTS = {
            "barrel", "bookshelf", "broken_pillar", "candelabra", "chest",
            "crate", "crate_reinforced", "crystals", "pot", "statuette"
    };
    private static final String[] CRYSTAL_TILES = {"r3c1", "r3c2", "r4c1"};
    private static final String[] CAVERN_TILES = {
            "crystal_blue", "crystal_purple", "hanging_vines", "mossy_brick", "platform_crystal_underside",
            "platform_left", "platform_middle", "platform_right", "spike_trap", "stone_arch", "stone_brick",
            "stone_cracked", "stone_floor_edge", "stone_pillar", "stone_rock"
    };

    CrystalTheme() {
        backgroundTint = new Color(0.72f, 0.76f, 0.9f, 1f);
        backdropTint = new Color(0.7f, 0.72f, 0.85f, 1f);
        particle = new Color(0.6f, 0.9f, 1f, 1f);
        particleAlternate = new Color(0.8f, 0.6f, 1f, 1f);
        gateClosed = "cr_gate_closed";
        gateOpen = "cr_gate_open";
        gateWidth = 32;
        gateHeight = 48;
        gateBottomEmpty = 3;
    }

    @Override
    void load() {
        for (String tile : CRYSTAL_TILES) {
            addPixelTexture("cr_" + tile, "tiles/crystal/tiles/tile_" + tile + ".png");
        }
        for (String object : CRYSTAL_OBJECTS) {
            addPixelTexture("cr_" + object, "tiles/crystal/objects/" + object + ".png");
        }
        for (String tile : CAVERN_TILES) {
            addPixelTexture("cv_" + tile, "tiles/cavern/" + tile + ".png");
        }
        GameApp.addSpriteSheet("cvTorch", "tiles/cavern/wall_torch_anim_sheet.png", 16, 16);
        addPixelTexture(gateClosed, "tiles/crystal/doors/arch_gate.png");
        addPixelTexture(gateOpen, "tiles/crystal/doors/arch_open.png");
    }

    @Override
    void dispose() {
        for (String tile : CRYSTAL_TILES) {
            GameApp.disposeTexture("cr_" + tile);
        }
        for (String object : CRYSTAL_OBJECTS) {
            GameApp.disposeTexture("cr_" + object);
        }
        for (String tile : CAVERN_TILES) {
            GameApp.disposeTexture("cv_" + tile);
        }
        GameApp.disposeSpritesheet("cvTorch");
        GameApp.disposeTexture(gateClosed);
        GameApp.disposeTexture(gateOpen);
    }

    @Override
    float pillarHalfWidth() {
        return TILE / 2f;
    }

    @Override
    void drawBackdrop(DungeonLevelScreen level, float[] pillars, float viewLeft, float viewRight, float time) {
        // stenen pilaren van de grond tot het plafond
        GameApp.getSpriteBatch().setColor(PILLAR_TINT);
        for (float x : pillars) {
            if (x < viewLeft - TILE || x > viewRight + TILE) {
                continue;
            }
            float top = Math.max(level.ceilingBottom(x - TILE / 2f), level.ceilingBottom(x + TILE / 2f - 1f));
            for (float y = level.groundAt(x); y < top; y += TILE) {
                GameApp.drawTexture("cv_stone_pillar", x - TILE / 2f, y, TILE, TILE);
            }
        }
    }

    @Override
    void drawPillarLights(DungeonLevelScreen level, float[] pillars, float viewLeft, float viewRight,
                          float time) {
        GameApp.getSpriteBatch().setColor(Color.WHITE);
        int torchFrame = (int) (time / 0.1f) % 6;
        for (float x : pillars) {
            if (x > viewLeft - TILE && x < viewRight + TILE) {
                GameApp.drawSpritesheetFrame("cvTorch", 0, (torchFrame + (int) x) % 6,
                        x - TILE / 2f, level.groundAt(x) + 200f, TILE, TILE);
            }
        }
    }

    @Override
    void drawGroundColumn(int[] heights, int column, float time) {
        int height = heights[column];
        float x = column * TILE;
        // diepe lagen worden steeds donkerder
        for (int row = 0; row < height - 1; row++) {
            float shade = 0.45f + 0.35f * row / Math.max(1, height - 1);
            GameApp.getSpriteBatch().setColor(shade, shade, shade + 0.08f, 1f);
            GameApp.drawTexture("cr_" + CRYSTAL_TILES[DungeonLevelScreen.hash(column, row) % CRYSTAL_TILES.length],
                    x, row * TILE, TILE, TILE);
        }
        GameApp.getSpriteBatch().setColor(Color.WHITE);
        int h = DungeonLevelScreen.hash(column, 7) % 20;
        String top = h == 0 ? "cv_mossy_brick" : (h < 8 ? "cv_stone_cracked" : "cv_stone_brick");
        float topY = (height - 1) * TILE;
        GameApp.drawTexture(top, x, topY, TILE, TILE);
        // rand bovenop (onderste 7 pixelrijen van het plaatje zijn gevuld)
        GameApp.drawTexture("cv_stone_floor_edge", x, height * TILE - 7 * PIXEL, TILE, TILE);

        if (height == DungeonLevelScreen.PIT_HEIGHT) {
            GameApp.drawTexture("cv_spike_trap", x, height * TILE, TILE, TILE);
        } else if (DungeonLevelScreen.hash(column, 3) % 7 == 0
                && column + 1 < heights.length && heights[column + 1] == height) {
            // kleine kristalletjes op de rand
            String crystal = DungeonLevelScreen.hash(column, 5) % 2 == 0 ? "cv_crystal_blue" : "cv_crystal_purple";
            GameApp.drawTexture(crystal, x + DungeonLevelScreen.hash(column, 9) % 16, height * TILE, TILE, TILE);
        }
    }

    @Override
    float[] platformBounds(int tiles) {
        return new float[]{4f, tiles * TILE - 8f};
    }

    @Override
    void drawPlatform(float x, int tiles, float surface) {
        if (tiles == 1) {
            // los kristalstapje: loopvlak op pixelrij 3 van boven
            GameApp.drawTexture("cv_platform_crystal_underside", x, surface - 13 * PIXEL, TILE, TILE);
            return;
        }
        // links/rechts beginnen op rij 3, het midden op rij 4: alles op hetzelfde loopvlak (rij 4)
        float imageY = surface - 12 * PIXEL;
        for (int i = 0; i < tiles; i++) {
            String tile = i == 0 ? "cv_platform_left" : (i == tiles - 1 ? "cv_platform_right" : "cv_platform_middle");
            GameApp.drawTexture(tile, x + i * TILE, imageY, TILE, TILE);
        }
    }

    @Override
    void drawCeilingColumn(int column, int thickness, float bottom) {
        float x = column * TILE;
        GameApp.getSpriteBatch().setColor(CEILING_TINT);
        for (int row = 0; row < thickness; row++) {
            String tile = row == 0 && DungeonLevelScreen.hash(column, 13) % 3 == 0
                    ? "cv_stone_cracked" : "cv_stone_rock";
            GameApp.drawTexture(tile, x, bottom + row * TILE, TILE, TILE);
        }
        GameApp.getSpriteBatch().setColor(Color.WHITE);
        if (column % 2 == 0 && DungeonLevelScreen.hash(column, 11) % 5 == 0) {
            // hangende kristallen (ondersteboven, 2x vergroot): bovenste 3 rijen zijn na het spiegelen leeg
            float scale = 2f;
            GameApp.drawTexture("cr_crystals", x, bottom - 32 * scale + 5 * scale, 48 * scale, 32 * scale,
                    0f, false, true);
        } else if (DungeonLevelScreen.hash(column, 17) % 5 == 0) {
            GameApp.drawTexture("cv_hanging_vines", x, bottom - TILE + PIXEL, TILE, TILE);
        }
    }
}
