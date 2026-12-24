package pl.zyqen;

import java.util.function.Consumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Wlasne GUI: wszystko rysowane recznie, mysz czytana co klatke. */
public class MenuScreen extends Screen {
    private static final String[] TABS = {"Dźwięki", "Kolory", "Linie", "Świat"};
    private static final String[] TARGETS = {"Linie", "Smuga", "Niebo"};
    private static final int W = 340, H = 220, R = 55;
    private static int tab, colorTarget;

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

        ctx.fill(px - 1, py - 1, px + W + 1, py + H + 1, 0xFFB26BFF);
        ctx.fill(px, py, px + W, py + H, 0xF21E0B33);
        ctx.fill(px, py, px + 85, py + H, 0xFF2D1250);
        ctx.drawTextWithShadow(textRenderer, "ZYQEN", px + 12, py + 10, 0xFFD9B3FF);
        ctx.drawTextWithShadow(textRenderer, "Visuals", px + 12, py + 21, 0xFF9B6BD0);

        for (int i = 0; i < TABS.length; i++) {
            if (box(ctx, TABS[i], px + 6, py + 42 + i * 24, 73, i == tab)) tab = i;
        }

        row = py + 12;
        if (tab == 0) sounds(ctx);
        else if (tab == 1) colors(ctx);
        else if (tab == 2) lines(ctx);
        else world(ctx);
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
        c.rainbow = toggle(ctx, "Tęcza", c.rainbow);
        slider(ctx, "Wielkość", c.size, 0.5f, 5, v -> c.size = v);
        slider(ctx, "Długość", c.length, 0.5f, 3, v -> c.length = v);
        slider(ctx, "Czas (s)", c.duration, 1, 30, v -> c.duration = v);
    }

    private void world(DrawContext ctx) {
        c.trail = toggle(ctx, "Smuga za graczem", c.trail);
        slider(ctx, "Czas smugi (s)", c.trailTime, 0.3f, 5, v -> c.trailTime = v);
        slider(ctx, "Wysokość smugi", c.trailHeight, 0.1f, 1.8f, v -> c.trailHeight = v);
        c.sky = toggle(ctx, "Własny kolor nieba", c.sky);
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
        ctx.fill(px + 245, py + 60, px + 310, py + 125, 0xFF000000 | MathHelper.hsvToRgb(h % 1.0f, s, v));

        row = py + 165;
        final float hue = h, sat = s;
        slider(ctx, "Jasność", v, 0.2f, 1, value -> setColor(hue, sat, value));
        if (colorTarget == 0 && c.rainbow) label(ctx, "Wyłącz tęczę w zakładce Linie");
        if (colorTarget == 2 && !c.sky) label(ctx, "Włącz niebo w zakładce Świat");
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

    private boolean over(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean box(DrawContext ctx, String text, int x, int y, int w, boolean active) {
        boolean hover = over(x, y, w, 20);
        ctx.fill(x, y, x + w, y + 20, active ? 0xFF8A3FFC : hover ? 0xFF5B2A99 : 0xFF3D1A66);
        ctx.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 6, 0xFFFFFFFF);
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
        ctx.drawTextWithShadow(textRenderer, text, px + 97, row, 0xFFC9A6FF);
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
