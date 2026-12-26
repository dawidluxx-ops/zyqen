package pl.zyqen;

import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Wlasne GUI: polprzezroczyste, z zaokraglonymi rogami i dzwiekiem klikania. */
public class MenuScreen extends Screen {
    private static final String[] TABS = {"Niebo", "Napisy", "Kolory", "Aura", "Smuga", "Dźwięki", "Czcionki", "Pasek", "Nóż"};
    private static final String[] HINTS = {"Wybierz wygląd nieba", "Tekst piosenki ze Spotify", "Koło kolorów",
            "Linie po uderzeniu i wokół ciebie", "Ślad za tobą, widoczny w F5", "Dźwięk uderzenia", "Czcionka napisów", "Plakietka u góry ekranu", "Nóż 3D zamiast miecza (klawisz R: oglądaj)"};
    private static final String[] TARGETS = {"Smuga", "Aura", "Niebo", "Napisy", "Akcent"};
    private static final float[] SWATCHES = {0f, 0.08f, 0.15f, 0.33f, 0.5f, 0.6f, 0.76f, 0.9f};
    private static final int W = 400, H = 256, R = 62;
    private static int tab, colorTarget;
    private static final Style FONT = Style.EMPTY.withFont(
            new StyleSpriteSource.Font(Identifier.of("zyqenvisuals", "ui")));

    private final Config c = ZyqenVisuals.config;
    private final long opened = System.currentTimeMillis();
    private boolean down = true, clicked;
    private int mx, my, px, py, row;
    private String drag;

    public MenuScreen() {
        super(Text.literal("ZyQen Visuals"));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x40080010);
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
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 200f);
        px = (width - W) / 2;
        py = (height - H) / 2 + (int) ((1 - open) * (1 - open) * 16);

        round(ctx, px, py, 99, H, 12, 0x60281440);
        round(ctx, px + 102, py, W - 102, H, 12, 0xF5050308);
        text(ctx, "ZyQen", px + 14, py + 14, 0xFFC08CFF);
        text(ctx, "Visuals", px + 14, py + 25, 0xFFFFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            int y = py + 40 + i * 23;
            boolean hover = over(px + 11, y, 82, 21);
            if (i == tab) {
                round(ctx, px + 11, y, 82, 21, 7, 0xC07B3FD0);
            } else if (hover) {
                round(ctx, px + 11, y, 82, 21, 7, 0x30FFFFFF);
            }
            round(ctx, px + 17, y + 8, 5, 5, 2, i == tab ? 0xFFFFFFFF : 0xFF9B6BD0);
            text(ctx, TABS[i], px + 28, y + 7, i == tab ? 0xFFFFFFFF : 0xFFCBB8E0);
            if (press(px + 11, y, 82, 21)) tab = i;
        }

        text(ctx, TABS[tab], px + 110, py + 13, 0xFFFFFFFF);
        text(ctx, HINTS[tab], px + 110, py + 25, 0xFF9C8AB5);
        row = py + 42;
        switch (tab) {
            case 0 -> sky(ctx);
            case 1 -> lyrics(ctx);
            case 2 -> colors(ctx);
            case 3 -> lines(ctx);
            case 4 -> trail(ctx);
            case 6 -> fonts(ctx);
            case 8 -> {
                c.knife = toggle(ctx, "Nóż zamiast miecza", c.knife);
                c.knifeGlow = toggle(ctx, "Poświata noża", c.knifeGlow);
                if (choice(ctx, "Model", Knife.TYPES[Math.floorMod(c.knifeType, 2)])) c.knifeType = 1 - Math.floorMod(c.knifeType, 2);
                if (choice(ctx, "Skin", Knife.SKINS[Math.floorMod(c.knifeSkin, Knife.SKINS.length)])) c.knifeSkin = Math.floorMod(c.knifeSkin + 1, Knife.SKINS.length);
                slider(ctx, "Wielkość", c.knifeSize, 0.5f, 2, v -> c.knifeSize = v);
                slider(ctx, "W prawo", c.knifeX, 0, 1, v -> c.knifeX = v);
                slider(ctx, "W górę", c.knifeY, -0.8f, 0.2f, v -> c.knifeY = v);
            }
            case 7 -> {
                c.bar = toggle(ctx, "Pasek u góry", c.bar);
                String[] modes = {"Tekst piosenki", "Nazwa piosenki", "ZyQen"};
                if (choice(ctx, "W pasku", modes[Math.floorMod(c.barText, 3)])) c.barText = Math.floorMod(c.barText + 1, 3);
                slider(ctx, "Wielkość", c.barSize, 0.6f, 2.5f, v -> c.barSize = v);
            }
            default -> sounds(ctx);
        }
    }

    /** Zaokraglony prostokat rysowany w pikselach ekranu, z wygladzonymi rogami. */
    private void round(DrawContext ctx, int x, int y, int w, int h, int radius, int color) {
        float g = (float) client.getWindow().getScaleFactor();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1 / g, 1 / g);
        int x0 = (int) (x * g), y0 = (int) (y * g), x1 = (int) ((x + w) * g), y1 = (int) ((y + h) * g);
        int r = (int) Math.min(radius * g, Math.min(x1 - x0, y1 - y0) / 2f);
        ctx.fill(x0, y0 + r, x1, y1 - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(r * r - dy * dy);
            int in = (int) inset;
            int soft = (int) ((color >>> 24) * (1 - (inset - in))) << 24 | color & 0xFFFFFF;
            for (int line : new int[]{y0 + i, y1 - 1 - i}) {
                ctx.fill(x0 + in + 1, line, x1 - in - 1, line + 1, color);
                ctx.fill(x0 + in, line, x0 + in + 1, line + 1, soft);
                ctx.fill(x1 - in - 1, line, x1 - in, line + 1, soft);
            }
        }
        ctx.getMatrices().popMatrix();
    }

    private boolean press(int x, int y, int w, int h) {
        if (!clicked || !over(x, y, w, h)) return false;
        clicked = false;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(
                SoundEvent.of(Identifier.of("zyqenvisuals", "uiclick")), 1.0f, 0.6f));
        return true;
    }

    private boolean button(DrawContext ctx, Text label, int x, int y, int w, int h, boolean active) {
        boolean hover = over(x, y, w, h);
        round(ctx, x, y, w, h, 7, active ? 0xC07B3FD0 : hover ? 0x90503078 : 0x60382255);
        ctx.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        return press(x, y, w, h);
    }

    private void sky(DrawContext ctx) {
        for (int i = -1; i < SkyDome.STYLES.length; i++) {
            int n = i + 1, x = px + 110 + n % 2 * 141, y = row + n / 2 * 40;
            boolean active = i < 0 ? !c.sky : c.sky && c.skyStyle == i;
            round(ctx, x - 1, y - 1, 137, 37, 9, active ? 0xFFC08CFF : over(x, y, 135, 35) ? 0x80FFFFFF : 0x20FFFFFF);
            int left = i < 0 ? 0x5A8CE0 : i == 0 ? MathHelper.hsvToRgb(c.skyHue % 1f, c.skySat, c.skyVal) : SkyDome.PRESETS[i][0];
            int right = i < 1 ? left : SkyDome.PRESETS[i][1];
            round(ctx, x, y, 135, 35, 8, 0xFF000000 | left);
            round(ctx, x + 70, y + 4, 60, 27, 8, 0xB0000000 | right);
            text(ctx, i < 0 ? "Zwykłe" : SkyDome.STYLES[i], x + 9, y + 14, 0xFFFFFFFF);
            if (press(x, y, 135, 35)) {
                c.sky = i >= 0;
                if (i >= 0) c.skyStyle = i;
            }
        }
        row += 128;
        slider(ctx, "Intensywność chmur", c.skyPower, 0.3f, 1.6f, v -> c.skyPower = v);
        text(ctx, "Jednolite: kolor ustawisz w Kolorach", px + 110, row + 4, 0xFF9C8AB5);
    }

    private void lyrics(DrawContext ctx) {
        boolean on = toggle(ctx, "Napisy ze Spotify", c.lyrics);
        if (on != c.lyrics) {
            c.lyrics = on;
            if (on) Lyrics.start();
            else Lyrics.stop();
        }
        round(ctx, px + 110, row, 276, 34, 8, 0x60382255);
        String song = Lyrics.song().isEmpty() ? Lyrics.status() : Lyrics.song();
        text(ctx, textRenderer.trimToWidth(song, 230), px + 118, row + 6, 0xFFFFFFFF);
        text(ctx, textRenderer.trimToWidth(Lyrics.status(), 230), px + 118, row + 17, 0xFF8FE0A8);
        round(ctx, px + 118, row + 29, 260, 2, 1, 0x50FFFFFF);
        round(ctx, px + 118, row + 29, Math.max(2, (int) (260 * Lyrics.progress())), 2, 1, 0xFFC08CFF);
        row += 39;
        if (button(ctx, txt("Neon: " + (c.neon ? "tak" : "nie")), px + 110, row, 89, 19, c.neon)) c.neon = !c.neon;
        if (button(ctx, txt("Cień: " + (c.shadow ? "tak" : "nie")), px + 203, row, 89, 19, c.shadow)) c.shadow = !c.shadow;
        String[] layouts = {"Rozrzucone", "Pojedyncze", "Równe"};
        if (button(ctx, txt(layouts[Math.floorMod(c.layout, 3)]), px + 296, row, 89, 19, c.layout != 2)) {
            c.layout = Math.floorMod(c.layout + 1, 3);
        }
        row += 24;
        slider(ctx, "Rozmiar", c.lyricsSize, 0.8f, 5, v -> c.lyricsSize = v);
        slider(ctx, "Odległość", c.lyricsDistance, 2.5f, 40, v -> c.lyricsDistance = v);
        slider(ctx, "Kąt w górę (90 = niebo)", c.lyricsAngle, 0, 90, v -> c.lyricsAngle = v);
        slider(ctx, "Synchronizacja (s)", c.lyricsOffset, -3, 3, v -> c.lyricsOffset = v);
    }

    private void fonts(DrawContext ctx) {
        for (int i = 0; i < LyricsStyle.NAMES.length; i++) {
            if (button(ctx, LyricsStyle.text(LyricsStyle.NAMES[i], i), px + 110 + i % 2 * 141, row + i / 2 * 29,
                    135, 25, c.lyricsFont == i)) c.lyricsFont = i;
        }
    }

    private void colors(DrawContext ctx) {
        for (int i = 0; i < TARGETS.length; i++) {
            if (button(ctx, txt(TARGETS[i]), px + 110 + i * 56, row, 52, 19, i == colorTarget)) colorTarget = i;
        }
        float h = colorTarget == 0 ? c.trailHue : colorTarget == 1 ? c.hue : colorTarget == 2 ? c.skyHue : colorTarget == 3 ? c.textHue : c.accentHue;
        float s = colorTarget == 0 ? c.trailSat : colorTarget == 1 ? c.saturation : colorTarget == 2 ? c.skySat : colorTarget == 3 ? c.textSat : c.accentSat;
        float v = colorTarget == 0 ? c.trailVal : colorTarget == 1 ? c.brightness : colorTarget == 2 ? c.skyVal : colorTarget == 3 ? c.textVal : c.accentVal;

        int cx = px + 178, cy = py + 134;
        round(ctx, cx - R - 3, cy - R - 3, R * 2 + 6, R * 2 + 6, R + 3, 0x40FFFFFF);
        for (int x = -R; x < R; x++) {
            for (int y = -R; y < R; y++) {
                double dist = Math.sqrt((x + 0.5) * (x + 0.5) + (y + 0.5) * (y + 0.5));
                if (dist > R) continue;
                ctx.fill(cx + x, cy + y, cx + x + 1, cy + y + 1,
                        0xFF000000 | MathHelper.hsvToRgb(angle(x, y), (float) (dist / R), v));
            }
        }
        int dx = mx - cx, dy = my - cy;
        if (dx * dx + dy * dy <= R * R && press(cx - R, cy - R, R * 2, R * 2)) drag = "wheel";
        if ("wheel".equals(drag)) {
            h = angle(dx, dy);
            s = (float) Math.min(1.0, Math.sqrt(dx * dx + dy * dy) / R);
            setColor(h, s, v);
        }
        int sx = cx + (int) (Math.cos(h * Math.PI * 2) * s * R);
        int sy = cy + (int) (Math.sin(h * Math.PI * 2) * s * R);
        round(ctx, sx - 5, sy - 5, 10, 10, 5, 0xFFFFFFFF);
        round(ctx, sx - 4, sy - 4, 8, 8, 4, 0xFF000000 | MathHelper.hsvToRgb(h % 1f, s, v));
        round(ctx, px + 262, py + 72, 120, 46, 9, 0xFF000000 | MathHelper.hsvToRgb(h % 1f, s, v));

        for (int i = 0; i < SWATCHES.length; i++) {
            int x = px + 110 + i * 22;
            round(ctx, x, py + 208, 16, 16, 8, 0xFF000000 | MathHelper.hsvToRgb(SWATCHES[i], 0.7f, 1f));
            if (press(x, py + 208, 16, 16)) setColor(SWATCHES[i], 0.7f, 1f);
        }
        if (button(ctx, txt("Biały"), px + 290, py + 207, 46, 18, false)) setColor(0f, 0f, 1f);
        final float hue = h, sat = s;
        row = py + 134;
        slider(ctx, "Jasność", v, 0.2f, 1, px + 262, 120, value -> setColor(hue, sat, value));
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

    private static float angle(int x, int y) {
        float a = (float) (Math.atan2(y, x) / (Math.PI * 2));
        return a < 0 ? a + 1 : a;
    }

    private void setColor(float h, float s, float v) {
        switch (colorTarget) {
            case 0 -> { c.trailHue = h; c.trailSat = s; c.trailVal = v; }
            case 1 -> { c.hue = h; c.saturation = s; c.brightness = v; }
            case 2 -> { c.skyHue = h; c.skySat = s; c.skyVal = v; c.sky = true; c.skyStyle = 0; }
            case 3 -> { c.textHue = h; c.textSat = s; c.textVal = v; }
            default -> { c.accentHue = h; c.accentSat = s; c.accentVal = v; }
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
        int x = px + 298;
        boolean hover = over(x, row, 88, 20);
        text(ctx, name, px + 110, row + 6, 0xFFFFFFFF);
        round(ctx, x, row, 88, 20, 7, hover ? 0x90503078 : 0x60382255);
        ctx.drawCenteredTextWithShadow(textRenderer, txt(value), x + 44, row + 6, 0xFFFFFFFF);
        row += 24;
        return press(x, row - 24, 88, 20);
    }

    private boolean toggle(DrawContext ctx, String name, boolean value) {
        int x = px + 352;
        text(ctx, name, px + 110, row + 6, 0xFFFFFFFF);
        round(ctx, x, row + 2, 32, 16, 8, value ? 0xFFA45CF0 : 0x80382255);
        round(ctx, value ? x + 18 : x + 2, row + 4, 12, 12, 6, 0xFFFFFFFF);
        row += 24;
        return press(x, row - 22, 32, 16) ? !value : value;
    }

    private void slider(DrawContext ctx, String name, float value, float min, float max, Consumer<Float> set) {
        slider(ctx, name, value, min, max, px + 110, 274, set);
    }

    private void slider(DrawContext ctx, String name, float value, float min, float max,
                        int x, int w, Consumer<Float> set) {
        text(ctx, name, x, row, 0xFFFFFFFF);
        String shown = String.format("%.1f", value);
        text(ctx, shown, x + w - textRenderer.getWidth(txt(shown)), row, 0xFFE9C8F2);
        round(ctx, x, row + 13, w, 3, 1, 0x80382255);
        int knob = x + (int) (MathHelper.clamp((value - min) / (max - min), 0f, 1f) * w);
        round(ctx, x, row + 13, Math.max(3, knob - x), 3, 1, 0xFFA45CF0);
        round(ctx, knob - 4, row + 10, 9, 9, 4, 0xFFFFFFFF);
        if (press(x - 4, row + 8, w + 8, 13)) drag = name;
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
