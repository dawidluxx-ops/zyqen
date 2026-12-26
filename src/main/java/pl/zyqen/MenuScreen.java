package pl.zyqen;

import java.util.function.Consumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Wlasne GUI: wszystko rysowane recznie, mysz czytana co klatke. */
public class MenuScreen extends Screen {
    private static final String[] TABS = {"Dźwięki", "Kolory", "Linie", "Smuga", "Niebo", "Tekst"};
    private static final String[] TARGETS = {"SMUGA", "HITY", "NIEBO", "TEKST", "AKCENT"};
    private static final int W = 380, H = 262, R = 68;
    private static int tab, colorTarget;
    private static final Style FONT = Style.EMPTY.withFont(
            new StyleSpriteSource.Font(Identifier.of("zyqenvisuals", "ui")));

    private final Config c = ZyqenVisuals.config;
    private boolean down = true, clicked;
    private int mx, my, px, py, row;
    private String drag;

    public MenuScreen() {
        super(Text.literal("Zyqen Visuals"));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x80100018);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        boolean now = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        clicked = now && !down;
        down = now;
        if (!down) drag = null;
        mx = mouseX;
        my = mouseY;
        px = (width - W) / 2;
        py = (height - H) / 2;

        round(ctx, px - 2, py - 2, W + 4, H + 4, 0xFF160720);
        round(ctx, px, py, W, H, 0xFF6E2F7C);
        ctx.fill(px + 100, py + 10, px + 101, py + H - 10, 0x40FFFFFF);
        text(ctx, "ZyQen Visuals", px + 14, py + 14, 0xFFFFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            int y = py + 42 + i * 30;
            boolean hover = over(px + 10, y, 80, 22);
            if (i == tab) {
                round(ctx, px + 10, y, 80, 22, 0xFFFFFFFF);
                round(ctx, px + 11, y + 1, 78, 20, 0xFF4E1D5C);
            } else if (hover) {
                round(ctx, px + 10, y, 80, 22, 0x30FFFFFF);
            }
            text(ctx, TABS[i], px + 20, y + 7, i == tab ? 0xFFFFFFFF : 0xFFE0C6E8);
            if (hover && clicked) tab = i;
        }

        row = py + 20;
        if (tab == 0) sounds(ctx);
        else if (tab == 1) colors(ctx);
        else if (tab == 2) lines(ctx);
        else if (tab == 3) trail(ctx);
        else if (tab == 4) sky(ctx);
        else lyrics(ctx);
    }

    private static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 3, y, x + w - 3, y + 1, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 3, color);
        ctx.fill(x, y + 3, x + w, y + h - 3, color);
        ctx.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
        ctx.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
    }

    private void sounds(DrawContext ctx) {
        c.sound = toggle(ctx, "Dźwięk uderzenia", c.sound);
        int n = ZyqenVisuals.SOUNDS.length;
        if (choice(ctx, "Rodzaj", ZyqenVisuals.SOUNDS[Math.floorMod(c.soundType, n)])) {
            c.soundType = Math.floorMod(c.soundType + 1, n);
            ZyqenVisuals.playSound();
        }
        if (choice(ctx, "Test", "Odsłuchaj")) ZyqenVisuals.playSound();
        slider(ctx, "Głośność", c.volume, 0, 1, v -> c.volume = v);
        slider(ctx, "Wysokość tonu", c.pitch, 0.5f, 1.5f, v -> c.pitch = v);
    }

    private void lines(DrawContext ctx) {
        c.aura = toggle(ctx, "Aura po uderzeniu", c.aura);
        c.self = toggle(ctx, "Aura wokół mnie (F5)", c.self);
        int n = ZyqenVisuals.AURA_STYLES.length;
        if (choice(ctx, "Rodzaj aury", ZyqenVisuals.AURA_STYLES[Math.floorMod(c.auraStyle, n)])) {
            c.auraStyle = Math.floorMod(c.auraStyle + 1, n);
        }
        c.rainbow = toggle(ctx, "Tęcza", c.rainbow);
        slider(ctx, "Wielkość", c.size, 0.5f, 5, v -> c.size = v);
        slider(ctx, "Długość linii", c.length, 0.5f, 3, v -> c.length = v);
        slider(ctx, "Czas po uderzeniu (s)", c.duration, 1, 30, v -> c.duration = v);
    }

    private void trail(DrawContext ctx) {
        c.trail = toggle(ctx, "Smuga za mną (F5)", c.trail);
        int n = ZyqenVisuals.TRAIL_STYLES.length;
        if (choice(ctx, "Wygląd", ZyqenVisuals.TRAIL_STYLES[Math.floorMod(c.trailStyle, n)])) {
            c.trailStyle = Math.floorMod(c.trailStyle + 1, n);
        }
        slider(ctx, "Czas smugi (s)", c.trailTime, 0.3f, 5, v -> c.trailTime = v);
        slider(ctx, "Wysokość", c.trailHeight, 0.1f, 1.8f, v -> c.trailHeight = v);
    }

    private void sky(DrawContext ctx) {
        c.sky = toggle(ctx, "Własny kolor nieba", c.sky);
        if (choice(ctx, "Oryginalne niebo", "Resetuj")) {
            c.sky = false;
            c.skyHue = 0.76f;
            c.skySat = 0.7f;
            c.skyVal = 0.6f;
        }
        text(ctx, "Kolor wybierzesz w zakładce Kolory", px + 116, row + 4, 0xFFD9B8E3);
    }

    private void lyrics(DrawContext ctx) {
        boolean on = toggle(ctx, "Tekst piosenki (Spotify)", c.lyrics);
        if (on != c.lyrics) {
            c.lyrics = on;
            if (on) Lyrics.start();
            else Lyrics.stop();
        }
        if (choice(ctx, "Tryb", c.lyricsWorld ? "W świecie" : "Na ekranie")) c.lyricsWorld = !c.lyricsWorld;
        c.neon = toggle(ctx, "Neon", c.neon);
        if (choice(ctx, "Miejsce (ekran)", LyricsHud.PLACES[Math.floorMod(c.lyricsPlace, 9)])) {
            c.lyricsPlace = Math.floorMod(c.lyricsPlace + 1, 9);
        }
        if (choice(ctx, "Grubość", LyricsHud.WEIGHTS[Math.floorMod(c.lyricsWeight, 4)])) {
            c.lyricsWeight = Math.floorMod(c.lyricsWeight + 1, 4);
        }
        c.lyricsNext = toggle(ctx, "Pokaż następną linijkę", c.lyricsNext);
        slider(ctx, "Rozmiar", c.lyricsSize, 0.8f, 3, v -> c.lyricsSize = v);
        slider(ctx, "Przesunięcie w czasie (s)", c.lyricsOffset, -3, 3, v -> c.lyricsOffset = v);
        text(ctx, textRenderer.trimToWidth(Lyrics.status(), 250), px + 116, row, 0xFFFFD27F);
        text(ctx, textRenderer.trimToWidth(Lyrics.song(), 210), px + 116, row + 12, 0xFFE9C8F2);
    }

    private void colors(DrawContext ctx) {
        for (int i = 0; i < TARGETS.length; i++) {
            int x = px + 106 + i * 54;
            boolean hover = over(x, py + 12, 52, 20);
            ctx.drawCenteredTextWithShadow(textRenderer, txt(TARGETS[i]), x + 26, py + 18,
                    i == colorTarget || hover ? 0xFFFFFFFF : 0xFFCFA8DA);
            if (i == colorTarget) ctx.fill(x + 8, py + 31, x + 44, py + 33, 0xFFFFFFFF);
            if (hover && clicked) colorTarget = i;
        }
        float h = colorTarget == 0 ? c.trailHue : colorTarget == 1 ? c.hue : colorTarget == 2 ? c.skyHue : colorTarget == 3 ? c.textHue : c.accentHue;
        float s = colorTarget == 0 ? c.trailSat : colorTarget == 1 ? c.saturation : colorTarget == 2 ? c.skySat : colorTarget == 3 ? c.textSat : c.accentSat;
        float v = colorTarget == 0 ? c.trailVal : colorTarget == 1 ? c.brightness : colorTarget == 2 ? c.skyVal : colorTarget == 3 ? c.textVal : c.accentVal;

        int cx = px + 188, cy = py + 125;
        for (int y = -R - 2; y <= R + 2; y++) {
            int edge = (int) Math.sqrt((R + 2) * (R + 2) - y * y);
            ctx.fill(cx - edge, cy + y, cx + edge, cy + y + 1, 0xFF160720);
        }
        for (int x = -R; x < R; x++) {
            for (int y = -R; y < R; y++) {
                double dist = Math.sqrt(x * x + y * y);
                if (dist > R) continue;
                ctx.fill(cx + x, cy + y, cx + x + 1, cy + y + 1,
                        0xFF000000 | MathHelper.hsvToRgb(angle(x, y), (float) (dist / R), v));
            }
        }
        int dx = mx - cx, dy = my - cy;
        if (clicked && dx * dx + dy * dy <= R * R) drag = "wheel";
        if ("wheel".equals(drag)) {
            h = angle(dx, dy);
            s = (float) Math.min(1.0, Math.sqrt(dx * dx + dy * dy) / R);
            setColor(h, s, v);
        }
        int sx = cx + (int) (Math.cos(h * Math.PI * 2) * s * R);
        int sy = cy + (int) (Math.sin(h * Math.PI * 2) * s * R);
        round(ctx, sx - 5, sy - 5, 10, 10, 0xFFFFFFFF);
        round(ctx, sx - 4, sy - 4, 8, 8, 0xFF000000 | MathHelper.hsvToRgb(h % 1.0f, s, v));

        text(ctx, "Wybrany kolor", px + 276, py + 70, 0xFFFFFFFF);
        round(ctx, px + 276, py + 84, 90, 50, 0xFF000000 | MathHelper.hsvToRgb(h % 1.0f, s, v));

        final float hue = h, sat = s;
        row = py + 148;
        slider(ctx, "Jasność", v, 0.2f, 1, px + 276, 90, value -> setColor(hue, sat, value));
        if (colorTarget == 1 && c.rainbow) text(ctx, "Tęcza jest włączona", px + 276, row, 0xFFFFD27F);
        if (colorTarget == 2 && !c.sky) text(ctx, "Włącz własne niebo", px + 276, row, 0xFFFFD27F);
    }

    private static float angle(int x, int y) {
        float a = (float) (Math.atan2(y, x) / (Math.PI * 2));
        return a < 0 ? a + 1 : a;
    }

    private void setColor(float h, float s, float v) {
        if (colorTarget == 0) {
            c.trailHue = h; c.trailSat = s; c.trailVal = v;
        } else if (colorTarget == 1) {
            c.hue = h; c.saturation = s; c.brightness = v;
        } else if (colorTarget == 2) {
            c.skyHue = h; c.skySat = s; c.skyVal = v;
        } else if (colorTarget == 3) {
            c.textHue = h; c.textSat = s; c.textVal = v;
        } else {
            c.accentHue = h; c.accentSat = s; c.accentVal = v;
        }
    }

    private void text(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, txt(s), x, y, color);
    }

    private static Text txt(String s) {
        return Text.literal(s).setStyle(FONT);
    }

    private boolean over(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Wiersz: nazwa po lewej, przycisk z wartoscia po prawej. */
    private boolean choice(DrawContext ctx, String name, String value) {
        int x = px + 278;
        boolean hover = over(x, row, 88, 20);
        text(ctx, name, px + 116, row + 6, 0xFFFFFFFF);
        round(ctx, x, row, 88, 20, hover ? 0xFF8E47A0 : 0xFF4E1D5C);
        ctx.drawCenteredTextWithShadow(textRenderer, txt(value), x + 44, row + 6, 0xFFFFFFFF);
        row += 24;
        return hover && clicked;
    }

    private boolean toggle(DrawContext ctx, String name, boolean value) {
        int x = px + 334;
        boolean hover = over(x, row + 2, 32, 16);
        text(ctx, name, px + 116, row + 6, 0xFFFFFFFF);
        round(ctx, x, row + 2, 32, 16, value ? 0xFFE08CF5 : 0xFF3A1446);
        round(ctx, value ? x + 18 : x + 2, row + 4, 12, 12, 0xFFFFFFFF);
        row += 24;
        return hover && clicked ? !value : value;
    }

    private void slider(DrawContext ctx, String name, float value, float min, float max, Consumer<Float> set) {
        slider(ctx, name, value, min, max, px + 116, 250, set);
    }

    private void slider(DrawContext ctx, String name, float value, float min, float max,
                        int x, int w, Consumer<Float> set) {
        text(ctx, name, x, row, 0xFFFFFFFF);
        String shown = String.format("%.1f", value);
        text(ctx, shown, x + w - textRenderer.getWidth(txt(shown)), row, 0xFFE9C8F2);
        ctx.fill(x, row + 13, x + w, row + 16, 0xFF3A1446);
        int knob = x + (int) (MathHelper.clamp((value - min) / (max - min), 0f, 1f) * w);
        ctx.fill(x, row + 13, knob, row + 16, 0xFFE08CF5);
        round(ctx, knob - 4, row + 10, 8, 9, 0xFFFFFFFF);
        if (clicked && over(x - 4, row + 8, w + 8, 13)) drag = name;
        if (name.equals(drag)) set.accept(min + MathHelper.clamp((mx - x) / (float) w, 0f, 1f) * (max - min));
        row += 24;
    }

    @Override
    public void removed() {
        c.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
