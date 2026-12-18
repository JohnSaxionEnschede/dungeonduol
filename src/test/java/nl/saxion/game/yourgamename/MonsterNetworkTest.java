package nl.saxion.game.yourgamename;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Elke soort vijand moet heel bij de andere spelers aankomen (online dungeon). */
class MonsterNetworkTest {

    @Test
    void everyKindSurvivesTheDungeonNetworkState() {
        for (Monster.Kind kind : Monster.Kind.values()) {
            for (int role = 0; role <= 2; role++) {
                Monster original = switch (role) {
                    case 1 -> Monster.stationed(kind, 144f, 1000f, 1600f);
                    case 2 -> Monster.minion(kind, 1200f, 144f, 1000f, 1600f);
                    default -> new Monster(kind, 777f, 192f);
                };
                original.takeDamage(5, 1f, true);
                assertEquals(role, original.getNetworkRole());

                StringBuilder sb = new StringBuilder("X ");
                original.writeDungeonNetworkState(sb);
                sb.append(" END");
                String[] parts = sb.toString().split(" ");

                Monster copy = Monster.networkCopy(kind, role, 0f, 0f, original.getAreaLeft(), original.getAreaRight());
                int next = copy.applyDungeonNetworkState(parts, 1);

                assertEquals("END", parts[next], kind + " leest het verkeerde aantal waarden");
                assertEquals(original.getX(), copy.getX(), 0.001f, kind.toString());
                assertEquals(original.getHealth(), copy.getHealth(), kind.toString());
                assertEquals(original.getGroundY(), copy.getGroundY(), 0.001f, kind.toString());
                assertEquals(original.getBodyY(), copy.getBodyY(), 0.001f, kind.toString());
                assertEquals(original.isBoss(), copy.isBoss(), kind.toString());
                assertEquals(original.isEngaged(), copy.isEngaged(), kind.toString());
            }
        }
    }
}
