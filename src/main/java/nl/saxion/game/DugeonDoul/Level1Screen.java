package nl.saxion.game.DugeonDoul;

import static nl.saxion.game.yourgamename.Monster.Kind.*;

/** Level 1 - Crystal Dungeon: trappen, een werewolf op een plateau en een kristalklim. */
public class Level1Screen extends DungeonLevelScreen {

    public Level1Screen() {
        super(createData());
    }

    private static LevelData createData() {
        LevelData level = new LevelData();
        level.screenName = "Level1";
        level.nextScreen = "Level2";
        level.number = 1;
        level.name = "Crystal Dungeon";
        level.background = "Textures/level1.png";
        level.theme = new CrystalTheme();
        level.columns = 150;
        level.terrain = new int[][]{
                {0, 8, 3}, {8, 11, 4}, {11, 14, 5}, {14, 17, 4},      // eerste trap
                {17, 46, 3},                                          // wave 1
                {46, 49, PIT_HEIGHT}, {49, 51, 3}, {51, 54, PIT_HEIGHT}, {54, 57, 3},
                {57, 60, 4}, {60, 76, 5},                             // werewolf op het plateau
                {76, 79, 4}, {79, 82, 2}, {82, 86, PIT_HEIGHT}, {86, 90, 2},
                {90, 97, 3}, {97, 101, 4}, {101, 105, 5},             // kristalklim
                {105, 108, PIT_HEIGHT}, {108, 112, 5}, {112, 116, 4},
                {116, 150, 3},                                        // wave 2 + de poort
        };
        level.platforms = new float[][]{
                {960f, 3, 130f}, {1248f, 3, 250f}, {1680f, 4, 130f},
                {2400f, 3, 120f},
                {3120f, 3, 130f},
                {4368f, 3, 130f}, {4608f, 2, 250f},
                {5856f, 4, 130f}, {6144f, 3, 250f}, {6528f, 4, 130f},
        };
        level.pillars = new float[]{470f, 1500f, 2000f, 3300f, 4500f, 5200f, 6000f, 6700f};

        level.backdrop("cr_bookshelf", 4f, 250f);
        level.backdrop("cr_broken_pillar", 4f, 2050f, 4350f);
        level.backdrop("cv_stone_arch", 6f, 3200f, 6500f);
        level.decor("cr_crystals", 3f, 650f, 1850f, 3450f, 4900f, 5700f, 6300f);
        level.decor("cr_barrel", 3f, 40f);
        level.decor("cr_crate", 3f, 100f);
        level.decor("cr_pot", 3f, 170f, 4650f);
        level.decor("cr_candelabra", 3f, 1150f, 3000f, 6800f);
        level.decor("cr_statuette", 3f, 2150f);
        level.decor("cr_chest", 3f, 7100f);

        level.beasts.add(new Beast(WEREWOLF, 3000f, 3500f));

        float finalCenter = level.width() - 640f;
        float gate = level.gateX();
        level.waves = () -> new Wave[]{
                new Wave(1512f, 1512f, 2, -1f, right(SKELETON), left(SKELETON), right(BAT)),
                new Wave(finalCenter - 250f, finalCenter, 2, gate,
                        right(SKELETON), left(SKELETON_ARCHER), right(GREATSWORD_SKELETON), left(BAT))
        };
        return level;
    }
}
