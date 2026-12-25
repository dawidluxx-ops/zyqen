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
    private static final String[] TABS = {"Dźwięki", "Kolory", "Linie", "Smuga", "Niebo"};
    private static final String[] TARGETS = {"Linie", "Smuga", "Niebo"};
    private static final int W = 340, H = 236, R = 55;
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

        // okno: boczny pasek + panel
        round(ctx, px - 1, py - 1, W + 2, H + 2, 0xFF6D3BB0);
        round(ctx, px, py, W, H, 0xFF1B0D2B);
        ctx.fill(px + 90, py + 8, px + W - 6, py + H - 8, 0xFF25123C);

        ctx.fill(px + 9, py + 9, px + 13, py + 21, 0xFFB56CFF);
        ctx.drawTextWithShadow(textRenderer, txt("ZyQen"), px + 17, py + 11, 0xFFB56CFF);
        ctx.drawTextWithShadow(textRenderer, txt("Visuals"), px + 17 + textRenderer.getWidth(txt("ZyQen ")), py + 11, 0xFFFFFFFF);

        for (int i = 0; i < TABS.length; i++) {
            int y = py + 36 + i * 26;
            boolean hover = over(px, y, 88, 22);
            if (i == tab) {
                ctx.fillGradient(px, y, px + 88, y + 22, 0xFF4A2275, 0xFF35185A);
                ctx.fill(px, y, px + 3, y + 22, 0xFFB56CFF);
            } else if (hover) {
                ctx.fill(px, y, px + 88, y + 22, 0xFF2D1649);
            }
            ctx.drawTextWithShadow(textRenderer, txt(TABS[i]), px + 14, y + 7, i == tab ? 0xFFFFFFFF : 0xFFB9A4CF);
            if (hover && clicked) tab = i;
        }

        row = py + 16;
        if (tab == 0) sounds(ctx);
        else if (tab == 1) colors(ctx);
        else if (tab == 2) lines(ctx);
        else if (tab == 3) trail(ctx);
        else sky(ctx);
    }

    private static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + 2, y + h - 2, color);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    private void sounds(DrawContext ctx) {
        c.sound = toggle(ctx, "Dźwięk uderzenia", c.sound);
        String name = ZyqenVisuals.SOUNDS[Math.floorMod(c.soundType, ZyqenVisuals.SOUNDS.length)];
        if (wide(ctx, "Rodzaj: " + name)) {
            c.soundType = Math.floorMod(c.soundType + 1, ZyqenVisuals.SOUNDS.length);
            ZyqenVisuals.playSound();
        }
        if (wide(ctx, "Odsłuchaj")) ZyqenVisuals.playSound();
        slider(ctx, "Głośność", c.volume, 0, 1, v -> c.volume = v);
        slider(ctx, "Wysokość", c.pitch, 0.5f, 1.5f, v -> c.pitch = v);
    }

    private void lines(DrawContext ctx) {
        c.aura = toggle(ctx, "Linie po uderzeniu", c.aura);
        c.self = toggle(ctx, "Podświetl siebie", c.self);
        c.rainbow = toggle(ctx, "Tęcza", c.rainbow);
        slider(ctx, "Wielkość", c.size, 0.5f, 5, v -> c.size = v);
        slider(ctx, "Długość", c.length, 0.5f, 3, v -> c.length = v);
        slider(ctx, "Czas (s)", c.duration, 1, 30, v -> c.duration = v);
    }

    private void trail(DrawContext ctx) {
        c.trail = toggle(ctx, "Smuga za graczem", c.trail);
        int n = ZyqenVisuals.TRAIL_STYLES.length;
        if (wide(ctx, "Wygląd: " + ZyqenVisuals.TRAIL_STYLES[Math.floorMod(c.trailStyle, n)])) {
            c.trailStyle = Math.floorMod(c.trailStyle + 1, n);
        }
        slider(ctx, "Czas smugi (s)", c.trailTime, 0.3f, 5, v -> c.trailTime = v);
        slider(ctx, "Wysokość smugi", c.trailHeight, 0.1f, 1.8f, v -> c.trailHeight = v);
    }

    private void sky(DrawContext ctx) {
        c.sky = toggle(ctx, "Własny kolor nieba", c.sky);
        if (wide(ctx, "Resetuj niebo")) {
            c.sky = false;
            c.skyHue = 0.76f;
            c.skySat = 0.7f;
            c.skyVal = 0.6f;
        }
        label(ctx, "Kolor wybierzesz w zakładce Kolory");
    }

    private void colors(DrawContext ctx) {
        for (int i = 0; i < TARGETS.length; i++) {
            if (box(ctx, TARGETS[i], px + 97 + i * 78, row, 74, i == colorTarget)) colorTarget = i;
        }
        float h = colorTarget == 0 ? c.hue : colorTarget == 1 ? c.trailHue : c.skyHue;
        float s = colorTarget == 0 ? c.saturation : colorTarget == 1 ? c.trailSat : c.skySat;
        float v = colorTarget == 0 ? c.brightness : colorTarget == 1 ? c.trailVal : c.skyVal;

        int cx = px + 165, cy = py + 100;
        for (int x = -R; x < R; x += 2) {
            for (int y = -R; y < R; y += 2) {
                double dist = Math.sqrt(x * x + y * y);
                if (dist > R) continue;
                ctx.fill(cx + x, cy + y, cx + x + 2, cy + y + 2,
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
        ctx.fill(sx - 3, sy - 3, sx + 3, sy + 3, 0xFFFFFFFF);
        ctx.fill(sx - 2, sy - 2, sx + 2, sy + 2, 0xFF000000 | MathHelper.hsvToRgb(h % 1.0f, s, v));
        ctx.fill(px + 250, py + 68, px + 315, py + 133, 0xFF000000 | MathHelper.hsvToRgb(h % 1.0f, s, v));

        row = py + 168;
        final float hue = h, sat = s;
        slider(ctx, "Jasność", v, 0.2f, 1, value -> setColor(hue, sat, value));
        if (colorTarget == 0 && c.rainbow) label(ctx, "Wyłącz tęczę w zakładce Linie");
        if (colorTarget == 2 && !c.sky) label(ctx, "Włącz niebo w zakładce Niebo");
    }

    private static float angle(int x, int y) {
        float a = (float) (Math.atan2(y, x) / (Math.PI * 2));
        return a < 0 ? a + 1 : a;
    }

    private void setColor(float h, float s, float v) {
        if (colorTarget == 0) {
            c.hue = h; c.saturation = s; c.brightness = v;
        } else if (colorTarget == 1) {
            c.trailHue = h; c.trailSat = s; c.trailVal = v;
        } else {
            c.skyHue = h; c.skySat = s; c.skyVal = v;
        }
    }

    private static Text txt(String s) {
        return Text.literal(s).setStyle(FONT);
    }

    private boolean over(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean box(DrawContext ctx, String text, int x, int y, int w, boolean active) {
        boolean hover = over(x, y, w, 20);
        int color = active ? 0xFF9446F5 : hover ? 0xFF573085 : 0xFF3A1D5C;
        for (int i = 0; i < 20; i++) {
            int slant = (19 - i) / 4;
            ctx.fill(x + slant, y + i, x + w - 4 + slant, y + i + 1, color);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, txt(text), x + w / 2, y + 6, 0xFFFFFFFF);
        return hover && clicked;
    }

    private boolean wide(DrawContext ctx, String text) {
        boolean pressed = box(ctx, text, px + 97, row, 230, false);
        row += 26;
        return pressed;
    }

    private boolean toggle(DrawContext ctx, String text, boolean value) {
        boolean pressed = box(ctx, text + ": " + (value ? "WŁ" : "WYŁ"), px + 97, row, 230, value);
        row += 26;
        return pressed != value;
    }

    private void label(DrawContext ctx, String text) {
        ctx.drawTextWithShadow(textRenderer, txt(text), px + 97, row, 0xFFC9A6FF);
    }

    private void slider(DrawContext ctx, String name, float value, float min, float max, Consumer<Float> set) {
        int x = px + 97, w = 230;
        label(ctx, name + ": " + String.format("%.1f", value));
        ctx.fill(x, row + 13, x + w, row + 17, 0xFF3D1A66);
        int knob = x + (int) ((value - min) / (max - min) * w);
        ctx.fill(x, row + 13, knob, row + 17, 0xFF8A3FFC);
        ctx.fill(knob - 3, row + 9, knob + 3, row + 21, 0xFFE3C7FF);
        if (clicked && over(x - 3, row + 7, w + 6, 16)) drag = name;
        if (name.equals(drag)) set.accept(min + MathHelper.clamp((mx - x) / (float) w, 0f, 1f) * (max - min));
        row += 28;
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
