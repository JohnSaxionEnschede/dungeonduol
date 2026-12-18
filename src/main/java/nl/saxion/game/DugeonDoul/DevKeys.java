package nl.saxion.game.DugeonDoul;

import com.badlogic.gdx.Input;
import nl.saxion.gameapp.GameApp;

/** Dev-hulpmiddel: druk op 9 om direct naar het volgende level te gaan. Zet ENABLED op false om uit te schakelen. */
final class DevKeys {
    static final boolean ENABLED = true;

    private DevKeys() {
    }

    /** @return true als er naar {@code nextScreen} is geschakeld. */
    static boolean checkNextLevel(String nextScreen) {
        if (ENABLED && GameApp.isKeyJustPressed(Input.Keys.NUM_9)) {
            GameApp.switchScreen(nextScreen);
            return true;
        }
        return false;
    }
}
