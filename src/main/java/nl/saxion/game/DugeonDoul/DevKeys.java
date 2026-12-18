package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import nl.saxion.gameapp.GameApp;

/** Dev-hulpmiddel: druk op 1, 2, 3 of 4 om direct naar dat level te gaan. Zet ENABLED op false om uit te schakelen. */
final class DevKeys {
    static final boolean ENABLED = true;

    private DevKeys() {
    }

    /** @return true als er naar een ander level is geschakeld. */
    static boolean checkLevelJump() {
        if (!ENABLED) {
            return false;
        }
        int[] keys = {Input.Keys.NUM_1, Input.Keys.NUM_2, Input.Keys.NUM_3, Input.Keys.NUM_4};
        for (int i = 0; i < keys.length; i++) {
            if (GameApp.isKeyJustPressed(keys[i]) || GameApp.isKeyJustPressed(Input.Keys.NUMPAD_1 + i)) {
                GameApp.switchScreen("Level" + (i + 1));
                return true;
            }
        }
        return false;
    }
}
