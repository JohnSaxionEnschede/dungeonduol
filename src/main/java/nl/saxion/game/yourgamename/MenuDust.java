package nl.saxion.game.yourgamename;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;

/** Stofwolkje dat onder de hoeken van een titelbord opstuift als het landt. */
public final class MenuDust {
    private static final int COUNT = 28;

    // posities relatief ten opzichte van het midden van het menu
    private final float[] x = new float[COUNT];
    private final float[] y = new float[COUNT];
    private final float[] vx = new float[COUNT];
    private final float[] vy = new float[COUNT];
    private final float[] life = new float[COUNT];
    private final float[] size = new float[COUNT];
    private final Color color = new Color();

    public void clear() {
        for (int i = 0; i < COUNT; i++) {
            life[i] = 0f;
        }
    }

    /** Spawnt stof onder de linker- en rechterhoek van een bord met halve breedte halfWidth. */
    public void spawn(float halfWidth, float bottomY) {
        for (int i = 0; i < COUNT; i++) {
            boolean leftSide = i % 2 == 0;
            x[i] = leftSide ? -halfWidth + MathUtils.random(0f, 80f) : halfWidth - MathUtils.random(0f, 80f);
            y[i] = bottomY + MathUtils.random(-6f, 10f);
            vx[i] = (leftSide ? -1f : 1f) * MathUtils.random(60f, 260f);
            vy[i] = MathUtils.random(10f, 110f);
            size[i] = MathUtils.random(8f, 20f);
            life[i] = MathUtils.random(0.6f, 1.1f);
        }
    }

    public void update(float delta) {
        for (int i = 0; i < COUNT; i++) {
            if (life[i] <= 0f) continue;
            life[i] -= delta;
            x[i] += vx[i] * delta;
            y[i] += vy[i] * delta;
            vx[i] *= 0.94f;
            vy[i] *= 0.94f;
            size[i] += 14f * delta;
        }
    }

    public void draw(float centerX, float centerY, float alpha) {
        for (int i = 0; i < COUNT; i++) {
            if (life[i] <= 0f) continue;
            color.set(0.80f, 0.78f, 0.72f, Math.min(1f, life[i]) * 0.55f * alpha);
            GameApp.drawCircle(centerX + x[i], centerY + y[i], size[i], color);
        }
    }
}
