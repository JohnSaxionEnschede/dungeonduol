package nl.saxion.game.DugeonDoul;

import static nl.saxion.game.yourgamename.Monster.Kind.*;

/** Level 3 - Overgrown Ruins: meteen de Orc Rider, daarna twee waves. */
public class Level3Screen extends DungeonLevelScreen {

    public Level3Screen() {
        super(createData());
    }

    private static LevelData createData() {
        LevelData level = new LevelData();
        level.screenName = "Level3";
        level.nextScreen = "Level4";
        level.number = 3;
        level.name = "Overgrown Ruins";
        level.background = "Textures/Level3.png";
        level.theme = TilesetTheme.ruins();
        level.skipKey = true;
        level.columns = 160;
        level.terrain = new int[][]{
                {0, 9, 2}, {9, 12, 3}, {12, 15, 4}, {15, 18, 5},      // tempeltrap
                {18, 40, 6},                                          // orc rider-arena bovenop
                {40, 43, 5}, {43, 46, 4}, {46, 49, 3},
                {49, 80, 2},                                          // wave 1: verzonken hof
                {80, 83, 3}, {83, 86, 4}, {86, 89, PIT_HEIGHT}, {89, 92, 4},
                {92, 98, 5},
                {98, 105, PIT_HEIGHT},                                // kapotte brug
                {105, 108, 4}, {108, 111, 3}, {111, 114, 2}, {114, 117, PIT_HEIGHT},
                {117, 120, 3}, {120, 123, 4}, {123, 126, 5}, {126, 127, 4},
                {127, 160, 3},                                        // wave 2 + de poort
        };
        level.platforms = new float[][]{
                {1296f, 4, 130f},                                     // een lange brug in het midden
                {2544f, 3, 130f}, {2832f, 4, 250f}, {3216f, 3, 130f},
                {4800f, 3, 150f},
                {6336f, 3, 130f}, {6624f, 4, 250f}, {7008f, 3, 130f},
        };
        level.pillars = new float[]{330f, 1000f, 1800f, 2400f, 3600f, 5900f, 6500f, 7200f};

        level.backdrop("ruins_statue_hooded", 5f, 1100f, 3100f, 6750f);
        level.decor("ruins_barrel", 3f, 40f);
        level.decor("ruins_barrel_2", 3f, 90f, 4500f);
        level.decor("ruins_crates", 3f, 170f, 6150f);
        level.decor("ruins_flower_bush", 3f, 950f, 1800f, 2500f, 3600f, 5800f, 6900f);
        level.decor("ruins_rocks_mossy", 3f, 2150f, 3750f, 7050f);
        level.decor("ruins_chest_gold", 3f, 500f, 4560f);

        level.beasts.add(new Beast(ORC_RIDER, 1012f, 1772f));

        float finalCenter = level.width() - 640f;
        float gate = level.gateX();
        level.waves = () -> new Wave[]{
                new Wave(3096f, 3096f, 3, -1f,
                        right(ORC), left(SLIME), right(ORC), right(SLIME), left(ORC)),
                new Wave(finalCenter - 250f, finalCenter, 3, gate,
                        right(ARMORED_ORC), left(SLIME), right(ORC), left(ORC))
        };
        return level;
    }
}
