package pl.zyqen;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Przezroczysta plakietka u gory: nazwa i skaczace slupki. */
public class TopBar {
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    public static void render(DrawContext ctx) {
        Config c = ZyqenVisuals.config;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!c.bar || mc.options.hudHidden) return;
        // w pasku: linijka piosenki, w przerwie tytul, bez muzyki nazwa
        String label = "ZyQen Visuals";
        if (c.barText != 2 && c.lyrics && !Lyrics.song().isEmpty()) {
            String[] now = Lyrics.current(c.lyricsOffset);
            label = c.barText == 1 || now == null || now[0].isBlank() ? Lyrics.song() : now[0];
        }
        Text name = LyricsStyle.text(label, 1);
        for (int end = label.length() - 1; end > 0 && mc.textRenderer.getWidth(name) > 220; end--) {
            name = LyricsStyle.text(label.substring(0, end) + "...", 1);
        }
        int w = mc.textRenderer.getWidth(name) + 44;
        float g = (float) mc.getWindow().getScaleFactor() * c.barSize;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(ctx.getScaledWindowWidth() / 2f, 4f);
        ctx.getMatrices().scale(c.barSize, c.barSize);
        round(ctx, -w / 2, 0, w, 20, 10, 0x70100818, g);
        ctx.drawText(mc.textRenderer, name, -w / 2 + 11, 6, 0xFFFFFFFF, false);
        Text clock = LyricsStyle.text(LocalTime.now().format(HOUR), 1);
        ctx.drawText(mc.textRenderer, clock, -w / 2 - mc.textRenderer.getWidth(clock) - 7, 6, 0xFFFFFFFF, false);

        double time = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < 4; i++) {
            // slupki skacza, gdy muzyka gra (albo gdy odczyt Spotify jest wylaczony)
            int h = c.lyrics && !Lyrics.playing() ? 3
                    : 3 + (int) (8 * Math.abs(Math.sin(time * (5.3 + i * 1.7) + i * 1.3)));
            round(ctx, w / 2 - 27 + i * 5, 10 - h / 2, 3, h, 1, 0xFFC08CFF, g);
        }
        ctx.getMatrices().popMatrix();
    }

    private static void round(DrawContext ctx, int x, int y, int w, int h, int radius, int color, float g) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1 / g, 1 / g);
        int x0 = (int) (x * g), y0 = (int) (y * g), x1 = (int) ((x + w) * g), y1 = (int) ((y + h) * g);
        int r = (int) Math.min(radius * g, Math.min(x1 - x0, y1 - y0) / 2f);
        ctx.fill(x0, y0 + r, x1, y1 - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int in = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            ctx.fill(x0 + in, y0 + i, x1 - in, y0 + i + 1, color);
            ctx.fill(x0 + in, y1 - 1 - i, x1 - in, y1 - i, color);
        }
        ctx.getMatrices().popMatrix();
    }
}
