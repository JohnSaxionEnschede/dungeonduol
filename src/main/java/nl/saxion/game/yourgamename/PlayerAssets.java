package nl.saxion.game.yourgamename;

import com.badlogic.gdx.graphics.Texture;
import nl.saxion.gameapp.GameApp;

/** Plaatjes van de knight, de archer en hun effecten; gedeeld door alle speel-schermen. */
public final class PlayerAssets {
    private static final String[][] SHEETS = {
            // archer
            {"archerIdle", "sprites/archer/Archer_Idle.png"},
            {"archerWalk", "sprites/archer/Archer_Walk.png"},
            {"archerLightAttack", "sprites/archer/Archer_Attack01.png"},
            {"archerHeavyAttack", "sprites/archer/Archer_Attack02.png"},
            {"archerDash", "sprites/archer/Archer_Dash.png"},
            {"archerHurt", "sprites/archer/Archer_Hurt.png"},
            {"archerDeath", "sprites/archer/Archer_Death.png"},
            {"archerAbility1", "sprites/archer/Archer_FireBow.png"},
            {"archerAbility2", "sprites/archer/Archer_Airstrike.png"},
            {"archerBarrage", "sprites/archer/Archer_Barrage.png"},
            // knight
            {"knightIdle", "sprites.knight/Knight_Idle.png"},
            {"knightWalk", "sprites.knight/Knight_Walk.png"},
            {"knightLightAttack", "sprites.knight/Knight_Attack01.png"},
            {"knightHeavyAttack", "sprites.knight/Knight_Attack02.png"},
            {"knightAbility1", "sprites.knight/Knight_Attack03.png"},
            {"knightAbility2", "sprites.knight/Knight_Shield_Bash.png"},
            {"knightDash", "sprites.knight/Knight_Dash.png"},
            {"knightBlock", "sprites.knight/Knight_Block.png"},
            {"knightHurt", "sprites.knight/Knight_Hurt.png"},
            {"knightDeath", "sprites.knight/Knight_Death.png"},
            // healing & sterretjes
            {"healPotion", "sprites.effects/Healing_Potion.png"},
            {"healGlow", "sprites.effects/Priest_Heal_effect.png"},
            {"stunStars", "sprites.effects/Stun_Stars.png"},
    };

    private PlayerAssets() {
    }

    public static void load() {
        Sfx.load();
        for (String[] sheet : SHEETS) {
            GameApp.addSpriteSheet(sheet[0], sheet[1], 100, 100);
        }
        GameApp.addTexture("piercingArrow", "sprites/archer/Arrow02.png", Texture.TextureFilter.Nearest);
    }

    public static void dispose() {
        Sfx.dispose();
        for (String[] sheet : SHEETS) {
            GameApp.disposeSpritesheet(sheet[0]);
        }
        GameApp.disposeTexture("piercingArrow");
    }
}
