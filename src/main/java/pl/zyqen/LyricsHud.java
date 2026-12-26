package pl.zyqen;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public class LyricsHud {
    public static final String[] PLACES = {"Góra lewo", "Góra środek", "Góra prawo", "Środek lewo",
            "Pod celownikiem", "Środek prawo", "Dół lewo", "Dół środek", "Dół prawo"};
    // ulamek ekranu (x, y) dla kazdego miejsca
    private static final float[][] SPOTS = {{0f, 0.08f}, {0.5f, 0.08f}, {1f, 0.08f}, {0f, 0.45f},
            {0.5f, 0.62f}, {1f, 0.45f}, {0f, 0.78f}, {0.5f, 0.76f}, {1f, 0.78f}};

    public static void render(DrawContext ctx) {
        Config c = ZyqenVisuals.config;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!c.lyrics || c.lyricsWorld || mc.options.hudHidden) return;
        String[] text = Lyrics.current(c.lyricsOffset);
        if (text == null) return;

        int rgb = MathHelper.hsvToRgb(c.textHue % 1.0f, c.textSat, c.textVal);
        line(ctx, mc.textRenderer, LyricsStyle.text(text[0]), c, 0, c.lyricsSize, 0xFF000000 | rgb);
        if (c.lyricsNext) {
            line(ctx, mc.textRenderer, LyricsStyle.text(text[1]), c,
                    11 * c.lyricsSize + 2, c.lyricsSize * 0.7f, 0x90000000 | rgb);
        }
    }

    private static void line(DrawContext ctx, TextRenderer font, Text text, Config c,
                             float below, float scale, int color) {
        float[] spot = SPOTS[Math.floorMod(c.lyricsPlace, SPOTS.length)];
        int screen = ctx.getScaledWindowWidth();
        float textWidth = font.getWidth(text);
        // dlugie linijki zmniejszamy, zeby nie wyszly poza ekran
        float size = Math.min(scale, (screen - 12) / Math.max(1f, textWidth));
        float x = 6 + (screen - 12 - textWidth * size) * spot[0];
        float y = ctx.getScaledWindowHeight() * spot[1] + below;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(size, size);
        if (c.neon) {
            int glow = color & 0xFFFFFF;
            for (int radius = 2; radius >= 1; radius--) {
                int alpha = (color >>> 24) * (radius == 2 ? 14 : 32) / 100;
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    ctx.getMatrices().pushMatrix();
                    ctx.getMatrices().translate((float) Math.cos(a) * radius, (float) Math.sin(a) * radius);
                    ctx.drawText(font, text, 0, 0, alpha << 24 | glow, false);
                    ctx.getMatrices().popMatrix();
                }
            }
            color = color & 0xFF000000 | LyricsStyle.brighten(glow);
        }
        ctx.drawText(font, text, 0, 0, color, !c.neon && c.shadow);
        ctx.getMatrices().popMatrix();
    }
}
