package nl.saxion.game.yourgamename;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import nl.saxion.gameapp.GameApp;

/**
 * Gedeelde stenen menustijl (titelbord, knoppen, torches) voor het startscherm en het pauzemenu.
 * Alle tekenmethodes hebben een alpha (0..1) zodat een menu in en uit kan faden.
 */
public final class StoneMenuStyle {
    public static final Color TEXT = new Color(0.94f, 0.89f, 0.74f, 1f);
    public static final Color TEXT_HOVER = new Color(1f, 0.93f, 0.62f, 1f);

    private static final Color STONE_EDGE = new Color(0.10f, 0.11f, 0.10f, 1f);
    private static final Color STONE_DARK = new Color(0.22f, 0.24f, 0.22f, 1f);
    private static final Color STONE = new Color(0.35f, 0.37f, 0.33f, 1f);
    private static final Color STONE_LIGHT = new Color(0.50f, 0.52f, 0.45f, 1f);
    private static final Color STONE_HOVER = new Color(0.58f, 0.56f, 0.44f, 1f);
    private static final Color MOSS = new Color(0.40f, 0.55f, 0.20f, 1f);
    private static final Color MOSS_DARK = new Color(0.22f, 0.34f, 0.12f, 1f);
    private static final Color CRYSTAL = new Color(0.30f, 0.70f, 1f, 1f);
    private static final Color CRYSTAL_LIGHT = new Color(0.82f, 0.96f, 1f, 1f);
    private static final Color TEXT_SHADOW = new Color(0.10f, 0.08f, 0.06f, 1f);
    private static final Color TORCH_WOOD = new Color(0.47f, 0.21f, 0.06f, 1f);
    private static final Color TORCH_CUP = new Color(0.71f, 0.33f, 0.04f, 1f);
    private static final Color TORCH_RIM = new Color(0.96f, 0.62f, 0.04f, 1f);

    private static final Color drawColor = new Color();
    private static final Color mixColor = new Color();

    private StoneMenuStyle() {
    }

    // ---------------- Titelbord ----------------

    public static void drawPlate(float cx, float cy, float w, float h, float time, float alpha) {
        float x = cx - w / 2f;
        float y = cy - h / 2f;

        // schaduw
        GameApp.drawRect(x + 10f, y - 12f, w, h, fade(0f, 0f, 0f, 0.35f, alpha));

        // puntige zijkanten (getrapt, pixel-stijl)
        Color edge = fade(STONE_EDGE, alpha);
        for (int s = 0; s < 4; s++) {
            float inset = s * h * 0.09f;
            float sideH = h * 0.73f - inset * 2f;
            if (sideH <= 0f) continue;
            float sideY = y + h * 0.135f + inset;
            GameApp.drawRect(x - 40f + inset, sideY, 48f, sideH, edge);
            GameApp.drawRect(x + w - 8f - inset, sideY, 48f, sideH, edge);
        }
        Color dark = fade(STONE_DARK, alpha);
        GameApp.drawRect(x - 30f, y + h * 0.2f, 40f, h * 0.6f, dark);
        GameApp.drawRect(x + w - 10f, y + h * 0.2f, 40f, h * 0.6f, dark);

        // body: rand, steen, binnenvlak
        GameApp.drawRect(x, y, w, h, fade(STONE_EDGE, alpha));
        GameApp.drawRect(x + 6f, y + 6f, w - 12f, h - 12f, fade(STONE, alpha));
        GameApp.drawRect(x + 6f, y + h - 20f, w - 12f, 14f, fade(STONE_LIGHT, alpha));
        GameApp.drawRect(x + 22f, y + 18f, w - 44f, h - 46f, fade(STONE_DARK, alpha));

        // stenen voegen
        edge = fade(STONE_EDGE, alpha);
        for (int i = 1; i < 6; i++) {
            GameApp.drawRect(x + i * w / 6f + (i % 2) * 18f, y + 6f, 4f, 12f, edge);
        }

        // mos op de bovenrand
        int mossCount = Math.max(8, Math.round(w / 24.6f));
        for (int i = 0; i < mossCount; i++) {
            float mx = x + 8f + i * (w - 16f) / (mossCount - 1);
            float r = 9f + (i * 7 % 5) * 2f;
            GameApp.drawCircle(mx, y + h, r, fade(i % 3 == 0 ? MOSS_DARK : MOSS, alpha));
        }

        // hangende ranken
        int vineCount = Math.max(6, Math.round(w / 45.7f));
        for (int i = 0; i < vineCount; i++) {
            float vx = x + 20f + i * (w - 40f) / (vineCount - 1);
            float len = 14f + (i * 37 % 6) * 9f;
            GameApp.drawRect(vx, y - len + 4f, 6f, len, fade(MOSS_DARK, alpha));
            GameApp.drawRect(vx - 2f, y - len, 10f, 8f, fade(MOSS, alpha));
        }

        // kristallen (midden boven + zijkanten), met zachte puls
        float pulse = 0.25f + 0.15f * MathUtils.sin(time * 3f);
        GameApp.drawCircle(cx, y + h + 18f, 40f, fade(CRYSTAL.r, CRYSTAL.g, CRYSTAL.b, pulse, alpha));
        drawCrystal(cx, y + h + 18f, 22f, alpha);
        drawCrystal(x - 22f, cy, 12f, alpha);
        drawCrystal(x + w + 22f, cy, 12f, alpha);
    }

    // ruitvormig kristal in pixel-stappen
    private static void drawCrystal(float cx, float cy, float size, float alpha) {
        float step = 4f;
        GameApp.drawRect(cx - size * 0.6f - 4f, cy - size - 4f, size * 1.2f + 8f, size * 2f + 8f,
                fade(STONE_EDGE, alpha));
        Color crystal = fade(CRYSTAL, alpha);
        for (float d = 0f; d < size; d += step) {
            float w = (size - d) * 1.2f;
            GameApp.drawRect(cx - w / 2f, cy + d, w, step, crystal);
            GameApp.drawRect(cx - w / 2f, cy - d - step, w, step, crystal);
        }
        GameApp.drawRect(cx - size * 0.25f, cy, size * 0.2f, size * 0.6f, fade(CRYSTAL_LIGHT, alpha));
    }

    // ---------------- Knoppen + torches ----------------

    public static void drawButton(float cx, float cy, float w, float h, float hover, float time, float alpha) {
        // warme gloed achter de geselecteerde knop
        if (hover > 0.01f) {
            drawPill(cx, cy, w + 60f, h + 34f, fade(1f, 0.55f, 0.15f, 0.22f * hover, alpha));
        }

        drawPill(cx + 6f, cy - 7f, w, h, fade(0f, 0f, 0f, 0.35f, alpha));            // schaduw
        drawPill(cx, cy, w + 8f, h + 8f, fade(STONE_EDGE, alpha));                     // rand
        drawPill(cx, cy, w, h, fade(mix(STONE, STONE_HOVER, hover), alpha));           // steen
        drawPill(cx, cy + h * 0.22f, w - 24f, h * 0.32f,
                fade(mix(STONE_LIGHT, TEXT_HOVER, hover * 0.35f), alpha));            // highlight

        // mosplukjes linksboven en rechtsonder
        GameApp.drawCircle(cx - w / 2f + 26f, cy + h / 2f - 2f, 9f, fade(MOSS, alpha));
        GameApp.drawCircle(cx - w / 2f + 40f, cy + h / 2f + 1f, 7f, fade(MOSS_DARK, alpha));
        GameApp.drawCircle(cx + w / 2f - 34f, cy - h / 2f + 3f, 7f, fade(MOSS, alpha));

        if (hover > 0.05f) {
            drawTorch(cx - w / 2f - 18f, cy, hover, time, 0f, alpha);
            drawTorch(cx + w / 2f + 18f, cy, hover, time, 1.7f, alpha);
        }
    }

    private static void drawTorch(float x, float y, float hover, float time, float phase, float alpha) {
        float a = alpha * Math.min(1f, hover * 1.5f);

        // houder
        GameApp.drawRect(x - 5f, y - 26f, 10f, 26f, fade(TORCH_WOOD, a));
        GameApp.drawRect(x - 13f, y - 2f, 26f, 10f, fade(TORCH_CUP, a));
        GameApp.drawRect(x - 13f, y + 6f, 26f, 4f, fade(TORCH_RIM, a));

        // flakkerende vlam
        float flicker = MathUtils.sin(time * 18f + phase) * 0.12f
                + MathUtils.sin(time * 31f + phase * 2f) * 0.08f;
        float s = hover * (1f + flicker);
        GameApp.drawCircle(x, y + 22f, 34f * s, fade(1f, 0.55f, 0.1f, 0.25f, a));                  // gloed
        GameApp.drawEllipseCentered(x, y + 24f, 22f * s, 34f * s, fade(0.95f, 0.35f, 0.05f, 1f, a)); // buiten
        GameApp.drawEllipseCentered(x, y + 21f, 14f * s, 22f * s, fade(1f, 0.75f, 0.15f, 1f, a));    // midden
        GameApp.drawEllipseCentered(x, y + 18f, 6f * s, 10f * s, fade(1f, 0.97f, 0.80f, 1f, a));     // kern
    }

    // knop met ronde uiteinden
    private static void drawPill(float cx, float cy, float w, float h, Color color) {
        float r = h / 2f;
        GameApp.drawRect(cx - w / 2f + r, cy - r, w - h, h, color);
        GameApp.drawCircle(cx - w / 2f + r, cy, r, color);
        GameApp.drawCircle(cx + w / 2f - r, cy, r, color);
    }

    // ---------------- Tekst ----------------

    /** Tekstkleur van een knop: lichter naarmate hij meer geselecteerd is. */
    public static Color buttonTextColor(float hover) {
        return mix(TEXT, TEXT_HOVER, hover);
    }

    public static void drawShadowText(String font, String text, float x, float y, Color color,
                               float offset, float scale, float alpha) {
        GameApp.getFont(font).getData().setScale(scale);
        GameApp.drawTextCentered(font, text, x + offset, y - offset, fade(TEXT_SHADOW, alpha));
        GameApp.drawTextCentered(font, text, x, y, fade(color, alpha));
        GameApp.getFont(font).getData().setScale(1f);
    }

    // ---------------- Kleurhulpjes ----------------

    private static Color fade(Color base, float alpha) {
        return drawColor.set(base.r, base.g, base.b, base.a * alpha);
    }

    private static Color fade(float r, float g, float b, float a, float alpha) {
        return drawColor.set(r, g, b, a * alpha);
    }

    private static Color mix(Color from, Color to, float amount) {
        return mixColor.set(from).lerp(to, amount);
    }
}
