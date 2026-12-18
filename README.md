# DungeonDuol

A two-player pixel-art dungeon crawler written in Java with
SaxionGameApp (built on libGDX).
A knight and an archer fight through four levels, seal themselves in with the guardians and
compete for the best score along the way.

> **School project.** DungeonDuol was made only as a school project. It is not sold or used
> commercially.

## Getting started

You need **JDK 17 or newer**. The Gradle wrapper downloads everything else.

```bash
git clone https://github.com/JohnSaxionEnschede/dungeonduol.git
cd dungeonduol
./gradlew build
java -jar build/libs/your-game-1.0.0.jar
```

On Windows use `.\gradlew build`. On macOS, run the game with
`java -XstartOnFirstThread -jar build/libs/your-game-1.0.0.jar`.

## Controls

Both players share one keyboard. Player 2 needs a numeric keypad.

| Action | Knight (player 1) | Archer (player 2) |
|---|---|---|
| Move | `A` `D` | `←` `→` |
| Jump | `W` | `↑` |
| Attack | `Space` or left click | `Num 1` or `/` |
| Heavy attack | `B` | `Num 2` |
| Ability 1 | `C` (flame sword) | `Num 3` (piercing shot) |
| Ability 2 | `V` (shield bash) | `Num 6` (arrow rain) |
| Block | `S` | — |
| Dash | `Left Shift` | `Num Enter` |
| Heal your partner | `Q` | `Num .` |

`Esc` opens the pause menu. `Enter` continues from the results screen.

## How to play

Each level mixes two **waves** of enemies with one or more **guardians**. Reach the gate after
beating them all.

| Level | Name | Order |
|---|---|---|
| 1 | Crystal Dungeon | wave → Werewolf → wave |
| 2 | Frost Cavern | wave → wave → Werebear |
| 3 | Overgrown Ruins | Orc Rider → wave → wave |
| 4 | Volcanic Depths | Elite Orc → wave → wave → Demon |

### Combat

- **Perfect block / dodge:** block or dash just as a yellow **!** appears above an enemy.
  It is stunned and takes double damage.
- **Block meter:** the knight can hold the shield for 3 seconds, then it has to recharge.
- **Reviving:** a fallen player comes back when the other one clears a wave.

### Guardians

Walking up to a guardian seals the arena until it dies. At half health it becomes **enraged**:
faster, and it calls for help. Some have a special move:

| Guardian | Warning | What to do |
|---|---|---|
| Werebear | JUMP! | jump over the shockwaves or stand on a platform |
| Orc Rider | GET UP HIGH! | get on a platform before it charges |
| Demon | KEEP MOVING! | leave the spot where embers appear |

### Coins and score

Enemies and chests drop coins. After every level the results screen shows kills, damage, coins,
perfect defends and a star rating for each player. There is nothing to spend coins on yet.

## Online multiplayer

Choose **ONLINE** in the main menu to play on two computers. Online mode currently runs on a
separate arena, not on the four levels above.

How it works and how to install the server is described (in Dutch) in
[MULTIPLAYER.md](MULTIPLAYER.md).

## Project layout

```
src/main/java/nl/saxion/game/
  Main.java          starts the game and registers the screens
  DugeonDoul/        menus, levels, level themes, coins and results
  yourgamename/      players, monsters, sounds, pause menu, online arena
  network/           client side of online play
src/main/resources/  sprites, textures, fonts and audio
server/              relay server for online play
```

To change a level, edit `DugeonDoul/LevelNScreen.java`: terrain, platforms, decorations, waves
and guardians are all plain data there. Enemy stats are in `yourgamename/Monster.java` and sound
volumes in `yourgamename/Sfx.java`.

## Tests

```bash
./gradlew test
```

## Work in progress

- The shop
- The final boss screen after level 4 is still a placeholder
- An options screen

## Assets and credits

Some sprites, textures and sounds in this game were made by others. They remain the property of
their creators, and we do not claim them as our own. We use them only for this school project and
have no intention of misusing them. Please do not copy or reuse these assets from this repository;
get them from their original creators, under their terms.

If you made one of these assets and want to be credited or have it removed, please open an issue
and we will take care of it.
