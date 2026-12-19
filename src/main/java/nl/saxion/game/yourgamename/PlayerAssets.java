package nl.saxion.game.yourgamename;

import com.badlogic.gdx.graphics.Texture;
import nl.saxion.gameapp.GameApp;

/** Plaatjes van de knight, de archer en hun effecten; gedeeld door alle speel-schermen. */
public final class PlayerAssets {
    private static final String[][] SHEETS = {
            // archer
            {"archerIdle", "sprites/Characters/archer/Archer_Idle.png"},
            {"archerWalk", "sprites/Characters/archer/Archer_Walk.png"},
            {"archerLightAttack", "sprites/Characters/archer/Archer_Attack01.png"},
            {"archerHeavyAttack", "sprites/Characters/archer/Archer_Attack02.png"},
            {"archerDash", "sprites/Characters/archer/Archer_Dash.png"},
            {"archerHurt", "sprites/Characters/archer/Archer_Hurt.png"},
            {"archerDeath", "sprites/Characters/archer/Archer_Death.png"},
            {"archerAbility1", "sprites/Characters/archer/Archer_FireBow.png"},
            {"archerAbility2", "sprites/Characters/archer/Archer_Airstrike.png"},
            {"archerBarrage", "sprites/Characters/archer/Archer_Barrage.png"},
            // knight
            {"knightIdle", "sprites/Characters/knight/Knight_Idle.png"},
            {"knightWalk", "sprites/Characters/knight/Knight_Walk.png"},
            {"knightLightAttack", "sprites/Characters/knight/Knight_Attack01.png"},
            {"knightHeavyAttack", "sprites/Characters/knight/Knight_Attack02.png"},
            {"knightAbility1", "sprites/Characters/knight/Knight_Attack03.png"},
            {"knightAbility2", "sprites/Characters/knight/Knight_Shield_Bash.png"},
            {"knightDash", "sprites/Characters/knight/Knight_Dash.png"},
            {"knightBlock", "sprites/Characters/knight/Knight_Block.png"},
            {"knightHurt", "sprites/Characters/knight/Knight_Hurt.png"},
            {"knightDeath", "sprites/Characters/knight/Knight_Death.png"},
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
        GameApp.addTexture("piercingArrow", "sprites/Characters/archer/Arrow02.png", Texture.TextureFilter.Nearest);
    }

    public static void dispose() {
        Sfx.dispose();
        for (String[] sheet : SHEETS) {
            GameApp.disposeSpritesheet(sheet[0]);
        }
        GameApp.disposeTexture("piercingArrow");
    }
}
