package nl.saxion.game.DugeonDoul;

import static nl.saxion.game.yourgamename.Monster.Kind.*;

/** Level 4 - Volcanic Depths: twee bewakers, daarna de eindbaas. */
public class Level4Screen extends DungeonLevelScreen {

    public Level4Screen() {
        super(createData());
    }

    private static LevelData createData() {
        LevelData level = new LevelData();
        level.screenName = "Level4";
        level.nextScreen = "Boss Duel";
        level.number = 4;
        level.name = "Volcanic Depths";
        level.background = "Textures/Level4.png";
        level.theme = TilesetTheme.volcanic();
        level.skipKey = true;
        level.columns = 170;
        level.terrain = new int[][]{
                {0, 10, 3},
                {10, 20, PIT_HEIGHT},                                 // lavameer
                {20, 23, 3},
                {23, 55, 4},                                          // wave 1
                {55, 58, PIT_HEIGHT}, {58, 61, 5}, {61, 64, PIT_HEIGHT}, {64, 67, 4},
                {67, 70, PIT_HEIGHT}, {70, 73, 3},                    // stapstenen
                {73, 76, 4}, {76, 92, 5},                             // werebear
                {92, 95, 4}, {95, 98, 3},
                {98, 112, PIT_HEIGHT},                                // groot lavameer
                {112, 115, 3},
                {115, 134, 4},                                        // werewolf
                {134, 137, 3}, {137, 139, PIT_HEIGHT},
                {139, 170, 3},                                        // wave 2 + de poort
        };
        level.platforms = new float[][]{
                {552f, 3, 110f}, {768f, 3, 150f},
                {1584f, 3, 130f}, {1872f, 3, 250f}, {2160f, 3, 130f},
                {3936f, 3, 130f},
                {4776f, 3, 110f}, {5016f, 3, 170f}, {5232f, 3, 120f},
                {5952f, 4, 130f},
                {7056f, 3, 130f}, {7344f, 4, 250f}, {7728f, 3, 130f},
        };
        level.pillars = new float[]{300f, 1400f, 2400f, 3800f, 4250f, 5700f, 6250f, 7200f, 7850f};

        level.decor("volcanic_barrel", 3f, 40f);
        level.decor("volcanic_crate", 3f, 110f, 3600f);
        level.decor("volcanic_brazier", 3f, 1150f, 2050f, 3750f, 5500f, 6150f, 7000f, 7900f);
        level.decor("volcanic_crystals_rocks", 3f, 1700f, 4000f, 5850f, 7500f);
        level.decor("volcanic_chest", 3f, 8060f);

        level.beasts.add(new Beast(WEREBEAR, 3750f, 4300f));
        level.beasts.add(new Beast(WEREWOLF, 5800f, 6300f));

        float finalCenter = level.width() - 640f;
        float gate = level.gateX();
        level.waves = () -> new Wave[]{
                new Wave(1944f, 1944f, 3, -1f,
                        right(SKELETON), left(BAT), right(GREATSWORD_SKELETON), right(SKELETON_ARCHER),
                        left(SKELETON)),
                new Wave(finalCenter - 250f, finalCenter, 3, gate,
                        right(GREATSWORD_SKELETON), left(SKELETON_ARCHER), right(BAT), left(SKELETON),
                        right(SKELETON_ARCHER))
        };
        return level;
    }
}
