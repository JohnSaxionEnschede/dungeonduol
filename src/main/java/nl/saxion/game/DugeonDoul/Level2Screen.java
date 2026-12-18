package nl.saxion.game.DugeonDoul;

import static nl.saxion.game.yourgamename.Monster.Kind.*;

/** Level 2 - Frost Cavern: twee waves, en de Werebear bewaakt de poort. */
public class Level2Screen extends DungeonLevelScreen {

    public Level2Screen() {
        super(createData());
    }

    private static LevelData createData() {
        LevelData level = new LevelData();
        level.screenName = "Level2";
        level.nextScreen = "Level3";
        level.number = 2;
        level.name = "Frost Cavern";
        level.background = "Textures/Level2.png";
        level.theme = TilesetTheme.frost();
        level.skipKey = true;
        level.columns = 156;
        level.terrain = new int[][]{
                {0, 10, 4}, {10, 13, 3},
                {13, 44, 2},                                          // wave 1
                {44, 47, 3}, {47, 58, PIT_HEIGHT}, {58, 61, 3}, {61, 64, 4},    // ravijn met ijsschotsen
                {64, 94, 3},                                          // wave 2
                {94, 97, 4}, {97, 100, PIT_HEIGHT}, {100, 103, 3},    // van schots naar schots
                {103, 106, 4}, {106, 109, 5}, {109, 115, 6}, {115, 119, 5},
                {119, 141, 4},                                        // werebear-arena
                {141, 156, 3},                                        // de poort
        };
        level.platforms = new float[][]{
                {864f, 3, 130f}, {1584f, 4, 130f}, {1872f, 3, 250f},
                {2328f, 3, 110f}, {2568f, 3, 140f},
                {3360f, 4, 130f}, {3648f, 3, 250f}, {4032f, 4, 130f},
                {5328f, 3, 130f},
                {5808f, 4, 130f}, {6384f, 4, 130f},                   // twee zijrichels, midden open
        };
        level.pillars = new float[]{420f, 1100f, 1900f, 3400f, 4300f, 5100f, 6150f, 7000f};

        level.decor("frost_barrel_snow", 3f, 40f);
        level.decor("frost_crate", 3f, 120f, 4400f);
        level.decor("frost_sack", 3f, 190f);
        level.decor("frost_crystal", 3f, 800f, 1500f, 3250f, 4250f, 5200f, 6700f);
        level.decor("frost_rocks", 3f, 1250f, 2900f, 6900f);
        level.decor("frost_chest", 3f, 1000f, 5400f);

        level.beasts.add(new Beast(WEREBEAR, 5860f, 6540f));

        float gate = level.gateX();
        level.waves = () -> new Wave[]{
                new Wave(1368f, 1368f, 2, -1f,
                        right(ARMORED_SKELETON), left(BAT), right(SKELETON_ARCHER), right(BAT)),
                new Wave(3792f, 3792f, 3, -1f,
                        right(ARMORED_SKELETON), left(BAT), right(GREATSWORD_SKELETON), left(SKELETON_ARCHER))
        };
        return level;
    }
}
