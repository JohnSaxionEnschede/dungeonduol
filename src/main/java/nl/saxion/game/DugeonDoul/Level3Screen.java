package nl.saxion.game.DugeonDoul;

import static nl.saxion.game.yourgamename.Monster.Kind.*;

/** Level 3 - Overgrown Ruins. */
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
                {0, 9, 2}, {9, 12, 3}, {12, 15, 4}, {15, 18, 5},
                {18, 24, 6},                                          // top van de tempeltrap
                {24, 27, 5}, {27, 30, 4}, {30, 36, 3},
                {36, 65, 2},                                          // wave 1: verzonken hof
                {65, 68, 3}, {68, 71, 4}, {71, 74, PIT_HEIGHT}, {74, 77, 4},
                {77, 96, 5},                                          // werewolf
                {96, 99, 4},
                {99, 106, PIT_HEIGHT},                                // kapotte brug
                {106, 109, 4}, {109, 112, 3}, {112, 115, 2}, {115, 118, PIT_HEIGHT},
                {118, 121, 3}, {121, 124, 4}, {124, 127, 5},
                {127, 160, 3},                                        // wave 2 + de poort
        };
        level.platforms = new float[][]{
                {864f, 4, 130f},
                {1968f, 3, 130f}, {2256f, 4, 250f}, {2640f, 3, 130f},
                {4128f, 4, 130f},
                {4848f, 3, 150f},
                {6336f, 3, 130f}, {6624f, 4, 250f}, {7008f, 3, 130f},
        };
        level.pillars = new float[]{330f, 1000f, 1900f, 2900f, 4000f, 4450f, 5900f, 6500f, 7200f};

        level.backdrop("ruins_statue_hooded", 5f, 1100f, 3000f, 6750f);
        level.decor("ruins_barrel", 3f, 40f);
        level.decor("ruins_barrel_2", 3f, 90f, 5000f);
        level.decor("ruins_crates", 3f, 170f, 6150f);
        level.decor("ruins_flower_bush", 3f, 950f, 1800f, 2500f, 3850f, 5800f, 6900f);
        level.decor("ruins_rocks_mossy", 3f, 2150f, 4300f, 7050f);
        level.decor("ruins_chest_gold", 3f, 7550f);

        level.beasts.add(new Beast(WEREWOLF, 3900f, 4450f));

        float finalCenter = level.width() - 640f;
        float gate = level.gateX();
        level.waves = () -> new Wave[]{
                new Wave(2424f, 2424f, 3, -1f,
                        right(SKELETON), left(SKELETON), right(SKELETON_ARCHER), right(BAT), left(BAT)),
                new Wave(finalCenter - 250f, finalCenter, 3, gate,
                        right(GREATSWORD_SKELETON), left(BAT), right(SKELETON_ARCHER), left(SKELETON))
        };
        return level;
    }
}
