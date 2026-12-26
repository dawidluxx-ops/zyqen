package pl.zyqen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

/** Tekst zawieszony w swiecie: linijka pojawia sie przed graczem i zostaje w miejscu. */
public class WorldLyrics {
    private static final Random RANDOM = new Random();
    private static final List<Line> SHOWN = new ArrayList<>();
    private static Object world;
    private static String lastKey = "";

    private static class Line {
        String[] words;
        Vec3d pos;
        Quaternionf facing;
        long born, died, speakTime;
    }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config c = ZyqenVisuals.config;
        if (!c.lyrics || !c.lyricsWorld || mc.player == null || mc.world != world) {
            SHOWN.clear();
            lastKey = "";
            world = mc.world;
            return;
        }
        long now = System.currentTimeMillis();
        Lyrics.Frame frame = Lyrics.frame(c.lyricsOffset);
        if (frame != null && !frame.key().equals(lastKey)) {
            lastKey = frame.key();
            if (!SHOWN.isEmpty()) {
                Line previous = SHOWN.get(SHOWN.size() - 1);
                if (previous.died == 0) previous.died = now;
            }
            if (!frame.text().isBlank()) SHOWN.add(spawn(ctx, mc, frame, now));
        }
        SHOWN.removeIf(l -> l.died != 0 && now - l.died > 1500);
        while (SHOWN.size() > 2) SHOWN.remove(0);
        for (Line line : SHOWN) draw(ctx, mc, c, line, now);
    }

    private static Line spawn(WorldRenderContext ctx, MinecraftClient mc, Lyrics.Frame frame, long now) {
        Line line = new Line();
        line.words = frame.text().split("\\s+");
        // losowy kat przed graczem i losowa wysokosc
        double yaw = Math.toRadians(mc.player.getYaw() + RANDOM.nextFloat() * 20 - 10);
        double distance = ZyqenVisuals.config.lyricsDistance;
        line.pos = mc.player.getEyePos().add(-Math.sin(yaw) * distance,
                ZyqenVisuals.config.lyricsHeight + RANDOM.nextFloat() * 0.5, Math.cos(yaw) * distance);
        // pochylone w dol, zeby z gory tez byly czytelne
        line.facing = new Quaternionf().rotationY((float) (Math.PI - yaw))
                .rotateX((float) Math.atan2(ZyqenVisuals.config.lyricsHeight, distance));
        line.born = now;
        // tekst ma czas tylko dla calych linijek, wiec tempo slow jest szacowane
        line.speakTime = Math.max(300, Math.min((long) (frame.length() * 0.85), line.words.length * 420L));
        return line;
    }

    private static void draw(WorldRenderContext ctx, MinecraftClient mc, Config c, Line line, long now) {
        float fade = line.died == 0 ? 1f : MathHelper.clamp(1f - (now - line.died) / 1500f, 0f, 1f);
        int alpha = (int) (255 * fade * Math.min(1f, (now - line.born) / 200f));
        if (alpha < 16) return;

        int shown = Math.min(line.words.length,
                1 + (int) ((now - line.born) * line.words.length / line.speakTime));
        TextRenderer font = mc.textRenderer;
        Vec3d camera = ctx.worldState().cameraRenderState.pos;
        MatrixStack matrices = ctx.matrices();

        matrices.push();
        double drift = line.died == 0 ? 0 : (now - line.died) / 1500.0;
        matrices.translate(line.pos.x - camera.x, line.pos.y - camera.y + drift, line.pos.z - camera.z);
        matrices.multiply(line.facing);
        // daleki tekst powiekszamy, zeby nadal byl widoczny
        float scale = 0.022f * c.lyricsSize * Math.max(1f, c.lyricsDistance / 5f);
        matrices.scale(scale, -scale, scale);

        int main = MathHelper.hsvToRgb(c.textHue % 1.0f, c.textSat, c.textVal);
        int accent = MathHelper.hsvToRgb(c.accentHue % 1.0f, c.accentSat, c.accentVal);
        int count = line.words.length;
        int perRow = count > 4 ? (count + 1) / 2 : count;
        float space = font.getWidth(LyricsStyle.text(" "));
        for (int start = 0, row = 0; start < count; start += perRow, row++) {
            int end = Math.min(count, start + perRow);
            float x = space / 2f;
            for (int i = start; i < end; i++) x -= (font.getWidth(LyricsStyle.text(line.words[i])) + space) / 2f;
            for (int i = start; i < Math.min(end, shown); i++) {
                Text word = LyricsStyle.text(line.words[i]);
                float in = MathHelper.clamp((now - line.born - i * line.speakTime / count) / 220f, 0f, 1f);
                matrices.push();
                matrices.translate(0f, row * 13f + (1f - in) * 5f, 0f);
                word(ctx, font, matrices, word, x, i == shown - 1 && line.died == 0 ? accent : main,
                        (int) (alpha * in), c.neon);
                matrices.pop();
                x += font.getWidth(word) + space;
            }
        }
        matrices.pop();
    }

    private static void word(WorldRenderContext ctx, TextRenderer font, MatrixStack matrices,
                             Text text, float x, int rgb, int alpha, boolean neon) {
        if (neon) {
            // poswiata: kilka coraz blizszych i mocniejszych kopii dookola liter
            float[] radius = {2.2f, 1.2f};
            float[] strength = {0.14f, 0.32f};
            for (int ring = 0; ring < 2; ring++) {
                matrices.push();
                matrices.translate(0f, 0f, ring * 0.15f);
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    print(ctx, font, matrices, text, x + (float) Math.cos(a) * radius[ring],
                            (float) Math.sin(a) * radius[ring], (int) (alpha * strength[ring]) << 24 | rgb, false);
                }
                matrices.pop();
            }
            rgb = LyricsStyle.brighten(rgb);
        }
        matrices.push();
        matrices.translate(0f, 0f, 0.4f);
        print(ctx, font, matrices, text, x, 0, alpha << 24 | rgb, !neon && ZyqenVisuals.config.shadow);
        matrices.pop();
    }

    private static void print(WorldRenderContext ctx, TextRenderer font, MatrixStack matrices,
                              Text text, float x, float y, int color, boolean shadow) {
        if ((color >>> 24) < 8) return;
        font.draw(text, x, y - 4, color, shadow, matrices.peek().getPositionMatrix(), ctx.consumers(),
                TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
    }
}
