package nl.saxion.game.DugeonDoul;

import static nl.saxion.game.yourgamename.Monster.Kind.*;

/** Level 4 - Volcanic Depths: Elite Orc, twee waves met blood monsters, en de Demon bij de poort. */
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
        level.columns = 178;
        level.terrain = new int[][]{
                {0, 10, 3},
                {10, 20, PIT_HEIGHT},                                 // lavameer
                {20, 23, 3},
                {23, 43, 5},                                          // elite orc-arena
                {43, 75, 4},                                          // wave 1
                {75, 78, PIT_HEIGHT}, {78, 81, 5}, {81, 84, PIT_HEIGHT}, {84, 87, 4},
                {87, 90, PIT_HEIGHT}, {90, 93, 3},                    // stapstenen
                {93, 96, 4}, {96, 98, 3},
                {98, 108, PIT_HEIGHT},                                // groot lavameer
                {108, 141, 4},                                        // wave 2
                {141, 144, 3}, {144, 146, PIT_HEIGHT},
                {146, 178, 3},                                        // orc rider-arena + de poort
        };
        level.platforms = new float[][]{
                {552f, 3, 110f}, {768f, 3, 150f},
                {1176f, 3, 110f}, {1464f, 3, 200f}, {1752f, 3, 290f},   // trap omhoog
                {2544f, 3, 130f}, {2832f, 3, 250f}, {3120f, 3, 130f},
                {4776f, 3, 110f}, {4992f, 3, 150f},
                {5664f, 3, 130f}, {5952f, 4, 250f}, {6288f, 3, 130f},
                {7248f, 3, 130f}, {7728f, 3, 130f},                   // twee eilandjes
        };
        level.pillars = new float[]{300f, 2400f, 3400f, 5500f, 6500f, 7500f, 8450f};

        level.decor("volcanic_barrel", 3f, 40f);
        level.decor("volcanic_crate", 3f, 110f, 3500f);
        level.decor("volcanic_brazier", 3f, 1150f, 2150f, 3450f, 5400f, 7100f, 8000f, 8450f);
        level.decor("volcanic_crystals_rocks", 3f, 1700f, 3300f, 5750f, 7500f);
        level.decor("volcanic_chest", 3f, 4100f, 6600f);

        level.beasts.add(new Beast(ELITE_ORC, 1204f, 1916f));
        level.beasts.add(new Beast(DEMON, 7204f, 7916f));

        level.waves = () -> new Wave[]{
                new Wave(2880f, 2880f, 3, -1f,
                        right(BLOOD_MONSTER), left(ORC), right(BLOOD_MONSTER), right(SKELETON_ARCHER),
                        left(ORC)),
                new Wave(5952f, 5952f, 3, -1f,
                        right(BLOOD_MONSTER), left(SKELETON_ARCHER), right(BLOOD_MONSTER), left(ARMORED_ORC),
                        right(BLOOD_MONSTER))
        };
        return level;
    }
}
