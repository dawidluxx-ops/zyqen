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
        SHOWN.removeIf(l -> l.died != 0 && now - l.died > 5000);
        while (SHOWN.size() > 4) SHOWN.remove(0);
        for (Line line : SHOWN) draw(ctx, mc, c, line, now);
    }

    private static Line spawn(WorldRenderContext ctx, MinecraftClient mc, Lyrics.Frame frame, long now) {
        Line line = new Line();
        line.words = frame.text().split("\\s+");
        // losowy kat przed graczem i losowa wysokosc
        double yaw = Math.toRadians(mc.player.getYaw() + RANDOM.nextFloat() * 50 - 25);
        double distance = 5.5 + RANDOM.nextFloat() * 2;
        line.pos = mc.player.getEyePos().add(-Math.sin(yaw) * distance,
                RANDOM.nextFloat() * 1.8 - 0.2, Math.cos(yaw) * distance);
        line.facing = new Quaternionf().rotationY((float) (Math.PI - yaw));
        line.born = now;
        // tekst ma czas tylko dla calych linijek, wiec tempo slow jest szacowane
        line.speakTime = Math.max(300, Math.min((long) (frame.length() * 0.85), line.words.length * 420L));
        return line;
    }

    private static void draw(WorldRenderContext ctx, MinecraftClient mc, Config c, Line line, long now) {
        float fade = line.died == 0 ? 1f : MathHelper.clamp(1f - (now - line.died) / 5000f, 0f, 1f);
        int alpha = (int) (255 * fade * Math.min(1f, (now - line.born) / 200f));
        if (alpha < 16) return;

        int shown = Math.min(line.words.length,
                1 + (int) ((now - line.born) * line.words.length / line.speakTime));
        TextRenderer font = mc.textRenderer;
        Vec3d camera = ctx.worldState().cameraRenderState.pos;
        MatrixStack matrices = ctx.matrices();

        matrices.push();
        matrices.translate(line.pos.x - camera.x, line.pos.y - camera.y, line.pos.z - camera.z);
        matrices.multiply(line.facing);
        float scale = 0.035f * c.lyricsSize;
        matrices.scale(scale, -scale, scale);

        float space = font.getWidth(LyricsStyle.text(" "));
        float total = -space;
        for (String word : line.words) total += font.getWidth(LyricsStyle.text(word)) + space;

        float x = -total / 2f;
        int main = MathHelper.hsvToRgb(c.textHue % 1.0f, c.textSat, c.textVal);
        int accent = MathHelper.hsvToRgb(c.accentHue % 1.0f, c.accentSat, c.accentVal);
        for (int i = 0; i < shown; i++) {
            Text word = LyricsStyle.text(line.words[i]);
            int rgb = i == shown - 1 && line.died == 0 ? accent : main;
            word(ctx, font, matrices, word, x, rgb, alpha, c.neon);
            x += font.getWidth(word) + space;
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
        print(ctx, font, matrices, text, x, 0, alpha << 24 | rgb, !neon);
        matrices.pop();
    }

    private static void print(WorldRenderContext ctx, TextRenderer font, MatrixStack matrices,
                              Text text, float x, float y, int color, boolean shadow) {
        if ((color >>> 24) < 8) return;
        font.draw(text, x, y - 4, color, shadow, matrices.peek().getPositionMatrix(), ctx.consumers(),
                TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
    }
}
