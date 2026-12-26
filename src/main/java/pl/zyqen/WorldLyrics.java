package pl.zyqen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.util.math.RotationAxis;

/** Tekst zawieszony w swiecie: linijka pojawia sie przed graczem i zostaje w miejscu. */
public class WorldLyrics {
    private static final Random RANDOM = new Random();
    private static final List<Line> SHOWN = new ArrayList<>();
    private static Object world;
    private static String lastKey = "";
    private static float side = -1f;

    private static class Line {
        String[] words;
        Vec3d pos;
        Quaternionf facing;
        long born, died, speakTime, seed;
        float side;
    }

    public static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config c = ZyqenVisuals.config;
        if (!c.lyrics || mc.player == null || mc.world != world) {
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
        SHOWN.removeIf(l -> l.died != 0 && now - l.died > 900);
        while (SHOWN.size() > 2) SHOWN.remove(0);
        for (Line line : SHOWN) draw(ctx, mc, c, line, now);
    }

    private static Line spawn(WorldRenderContext ctx, MinecraftClient mc, Lyrics.Frame frame, long now) {
        Line line = new Line();
        line.words = frame.text().split("\\s+");
        // raz po lewej, raz po prawej, zeby linijki na siebie nie nachodzily
        side = -side;
        line.side = side;
        line.seed = RANDOM.nextLong();
        float distance = ZyqenVisuals.config.lyricsDistance;
        double yaw = Math.toRadians(mc.player.getYaw());
        double up = Math.toRadians(ZyqenVisuals.config.lyricsAngle);
        line.facing = new Quaternionf().rotationY((float) (Math.PI - yaw)).rotateX((float) up);
        Vector3f across = line.facing.transform(new Vector3f(side * distance * 0.38f, side * distance * 0.04f, 0f));
        line.pos = mc.player.getEyePos().add(
                -Math.sin(yaw) * Math.cos(up) * distance + across.x,
                Math.sin(up) * distance + across.y,
                Math.cos(yaw) * Math.cos(up) * distance + across.z);
        line.born = now;
        // tekst ma czas tylko dla calych linijek, wiec tempo slow jest szacowane
        line.speakTime = Math.max(300, Math.min((long) (frame.length() * 0.85), line.words.length * 420L));
        return line;
    }

    private static void draw(WorldRenderContext ctx, MinecraftClient mc, Config c, Line line, long now) {
        float fade = line.died == 0 ? 1f : MathHelper.clamp(1f - (now - line.died) / 900f, 0f, 1f);
        int alpha = (int) (255 * fade * Math.min(1f, (now - line.born) / 200f));
        if (alpha < 16) return;

        int shown = Math.min(line.words.length,
                1 + (int) ((now - line.born) * line.words.length / line.speakTime));
        TextRenderer font = mc.textRenderer;
        Vec3d camera = ctx.worldState().cameraRenderState.pos;
        MatrixStack matrices = ctx.matrices();

        matrices.push();
        double drift = line.died == 0 ? 0 : (now - line.died) / 1500.0;
        Vec3d offset = line.pos.subtract(camera).add(0, drift, 0);
        float scale = 0.022f * c.lyricsSize * Math.max(1f, c.lyricsDistance / 5f);
        double near = fit(mc, line, camera, offset, 70 * scale, 30 * scale);
        matrices.translate(offset.x * near, offset.y * near, offset.z * near);
        matrices.multiply(line.facing);
        // daleki tekst powiekszamy, zeby nadal byl widoczny
        scale *= (float) near;
        matrices.scale(scale, -scale, scale);

        int main = MathHelper.hsvToRgb(c.textHue % 1.0f, c.textSat, c.textVal);
        int accent = MathHelper.hsvToRgb(c.accentHue % 1.0f, c.accentSat, c.accentVal);
        int count = line.words.length;
        float space = font.getWidth(LyricsStyle.text(" "));
        Random random = new Random(line.seed);
        if (c.layout == 1) { // kazde slowo osobno: gora, dol, srodek
            float[][] spots = {{-42f, -26f}, {38f, 22f}, {0f, -2f}, {44f, -22f}, {-40f, 24f}};
            for (int i = 0; i < shown; i++) {
                float[] spot = spots[i % spots.length];
                float x = spot[0] + random.nextFloat() * 10f - 5f;
                float size = 0.85f + random.nextFloat() * 0.6f;
                float tilt = random.nextFloat() * 14f - 7f;
                if (shown - i > 4) continue; // starsze znikaja, zeby sie nie nakladaly
                Text word = LyricsStyle.text(line.words[i]);
                float in = MathHelper.clamp((now - line.born - i * line.speakTime / count) / 220f, 0f, 1f);
                matrices.push();
                matrices.translate(x, spot[1] + (1f - in) * 5f, 0f);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tilt));
                matrices.scale(size, size, 1f);
                word(ctx, font, matrices, word, -font.getWidth(word) / 2f,
                        i == shown - 1 && line.died == 0 ? accent : main, (int) (alpha * in), c.neon);
                matrices.pop();
            }
            matrices.pop();
            return;
        }
        // uklad rozrzucony: po dwa slowa w rzedzie, raz wyzej, raz nizej, rozne wielkosci
        int perRow = c.layout == 0 ? 2 : count > 4 ? (count + 1) / 2 : count;
        int rows = (count + perRow - 1) / perRow;
        for (int start = 0, row = 0; start < count; start += perRow, row++) {
            int end = Math.min(count, start + perRow);
            float x = space / 2f;
            for (int i = start; i < end; i++) x -= (font.getWidth(LyricsStyle.text(line.words[i])) + space) / 2f;
            float shift = c.layout == 0 ? random.nextFloat() * 40f - 20f : 0f;
            float size = c.layout == 0 ? 0.75f + random.nextFloat() * 0.65f : 1f;
            float tilt = c.layout == 0 ? random.nextFloat() * 16f - 8f : 0f;
            float y = (row - (rows - 1) / 2f) * (c.layout == 0 ? 17f : 13f);
            matrices.push();
            matrices.translate(shift, y, 0f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tilt));
            matrices.scale(size, size, 1f);
            for (int i = start; i < Math.min(end, shown); i++) {
                Text word = LyricsStyle.text(line.words[i]);
                float in = MathHelper.clamp((now - line.born - i * line.speakTime / count) / 220f, 0f, 1f);
                float bump = c.layout == 0 ? (i % 2 == 0 ? -3f : 4f) : 0f;
                matrices.push();
                matrices.translate(0f, bump + (1f - in) * 5f, 0f);
                word(ctx, font, matrices, word, x, i == shown - 1 && line.died == 0 ? accent : main,
                        (int) (alpha * in), c.neon);
                matrices.pop();
                x += font.getWidth(word) + space;
            }
            matrices.pop();
        }
        matrices.pop();
    }

    /** Jaka czesc drogi od oka do napisu jest wolna od blokow (1 = cala). */
    private static double fit(MinecraftClient mc, Line line, Vec3d eye, Vec3d offset, float halfWidth, float halfHeight) {
        Vector3f across = line.facing.transform(new Vector3f(1f, 0f, 0f));
        Vector3f up = line.facing.transform(new Vector3f(0f, 1f, 0f));
        double near = 1.0;
        for (int i = -2; i <= 2; i++) {
            for (int j = -1; j <= 1; j++) {
                Vec3d point = offset.add(across.x * halfWidth * i / 2 + up.x * halfHeight * j,
                        across.y * halfWidth * i / 2 + up.y * halfHeight * j,
                        across.z * halfWidth * i / 2 + up.z * halfHeight * j);
                HitResult hit = mc.world.raycast(new RaycastContext(eye, eye.add(point),
                        RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player));
                if (hit.getType() != HitResult.Type.MISS) {
                    near = Math.min(near, hit.getPos().distanceTo(eye) / point.length() * 0.9);
                }
            }
        }
        return Math.max(near, 0.6 / Math.max(0.6, offset.length()));
    }

    private static void word(WorldRenderContext ctx, TextRenderer font, MatrixStack matrices,
                             Text text, float x, int rgb, int alpha, boolean neon) {
        if (neon) {
            float half = font.getWidth(text) / 2f;
            // lekkie migotanie jak przy pochodni
            float flicker = 0.93f + 0.07f * (float) Math.sin(System.currentTimeMillis() / 130.0 + x);
            float strength = alpha * flicker;
            VertexConsumer buffer = ctx.consumers().getBuffer(RenderLayers.debugQuads());
            Glow.draw(buffer, matrices.peek().getPositionMatrix(), x + half, 0f, half + 16f, 17f, rgb, strength * 0.34f);
            Glow.draw(buffer, matrices.peek().getPositionMatrix(), x + half, 0f, half + 5f, 9f, rgb, strength * 0.42f);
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
