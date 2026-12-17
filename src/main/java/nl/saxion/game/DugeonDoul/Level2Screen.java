package nl.saxion.game.DugeonDoul;

import static nl.saxion.game.yourgamename.Monster.Kind.*;

/** Level 2 - Frost Cavern. */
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
                {44, 47, 3},
                {47, 58, PIT_HEIGHT},                                 // ravijn met ijsschotsen
                {58, 61, 3}, {61, 64, 4},
                {64, 82, 5},                                          // werebear
                {82, 85, 4}, {85, 88, PIT_HEIGHT}, {88, 91, 3}, {91, 94, PIT_HEIGHT},
                {94, 97, 4}, {97, 100, PIT_HEIGHT}, {100, 103, 3},    // van schots naar schots
                {103, 106, 4}, {106, 109, 5}, {109, 115, 6}, {115, 119, 5}, {119, 123, 4},
                {123, 156, 3},                                        // wave 2 + de poort
        };
        level.platforms = new float[][]{
                {864f, 3, 130f}, {1584f, 4, 130f}, {1872f, 3, 250f},
                {2328f, 3, 110f}, {2568f, 3, 140f},
                {3456f, 3, 130f},
                {5328f, 3, 130f},
                {6192f, 4, 130f}, {6480f, 3, 250f}, {6864f, 4, 130f},
        };
        level.pillars = new float[]{420f, 1100f, 1900f, 3250f, 3800f, 5100f, 6300f, 7000f};

        level.decor("frost_barrel_snow", 3f, 40f);
        level.decor("frost_crate", 3f, 120f, 5850f);
        level.decor("frost_sack", 3f, 190f);
        level.decor("frost_crystal", 3f, 800f, 1500f, 3050f, 3650f, 5200f, 6700f);
        level.decor("frost_rocks", 3f, 1250f, 2900f, 6050f);
        level.decor("frost_chest", 3f, 7360f);

        level.beasts.add(new Beast(WEREBEAR, 3200f, 3700f));

        float finalCenter = level.width() - 640f;
        float gate = level.gateX();
        level.waves = () -> new Wave[]{
                new Wave(1368f, 1368f, 2, -1f,
                        right(SKELETON), left(BAT), right(SKELETON_ARCHER), right(BAT)),
                new Wave(finalCenter - 250f, finalCenter, 3, gate,
                        right(SKELETON), left(BAT), right(GREATSWORD_SKELETON), left(SKELETON_ARCHER))
        };
        return level;
    }
}
