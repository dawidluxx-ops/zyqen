package pl.zyqen;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/** Kopula z chmurami mglawicy, zorza itd. rysowana daleko za terenem. */
public class SkyDome {
    public static final String[] STYLES = {"Jednolite", "Mgławica", "Zachód", "Zorza", "Galaktyka"};
    public static final int[][] PRESETS = {null, {0x2A0A57, 0x8B30E0, 0xE0409A}, {0xD98A55, 0xF7C48A, 0x9A5A8A},
            {0x07142E, 0x20E0A0, 0x4070FF}, {0x05051A, 0x2A2A80, 0x7A30A0}};
    private static final int SEG = 96, RING = 36;
    private static final int[][] COLORS = new int[RING + 1][SEG + 1];
    private static String built = "";

    public static int baseColor() {
        Config c = ZyqenVisuals.config;
        int style = Math.floorMod(c.skyStyle, STYLES.length);
        return style == 0 ? MathHelper.hsvToRgb(c.skyHue % 1.0f, c.skySat, c.skyVal) : PRESETS[style][0];
    }

    public static void render(WorldRenderContext ctx) {
        Config c = ZyqenVisuals.config;
        MinecraftClient mc = MinecraftClient.getInstance();
        int style = Math.floorMod(c.skyStyle, STYLES.length);
        if (!c.sky || style == 0 || mc.world == null
                || mc.gameRenderer.getCamera().getSubmersionType() != CameraSubmersionType.NONE) return;
        String key = style + ":" + c.skyPower;
        if (!key.equals(built)) {
            build(style, c.skyPower);
            built = key;
        }
        float radius = mc.options.getClampedViewDistance() * 16 * 1.6f;
        // chmury powoli sie obracaja
        double turn = (System.currentTimeMillis() % 600000L) / 600000.0 * Math.PI * 2;
        Matrix4f m = ctx.matrices().peek().getPositionMatrix();
        VertexConsumer b = ctx.consumers().getBuffer(RenderLayers.debugQuads());
        for (int r = 0; r < RING; r++) {
            for (int s = 0; s < SEG; s++) {
                vertex(b, m, radius, turn, r, s);
                vertex(b, m, radius, turn, r, s + 1);
                vertex(b, m, radius, turn, r + 1, s + 1);
                vertex(b, m, radius, turn, r + 1, s);
            }
        }
        if (style == 4 || style == 3 || style == 1) {
            java.util.Random random = new java.util.Random(5);
            for (int i = 0; i < (style == 4 ? 600 : 150); i++) {
                double az = random.nextDouble() * Math.PI * 2 + turn, el = 0.12 + random.nextDouble() * 1.4;
                float x = (float) (Math.cos(el) * Math.cos(az)) * radius * 0.99f;
                float y = (float) Math.sin(el) * radius * 0.99f;
                float z = (float) (Math.cos(el) * Math.sin(az)) * radius * 0.99f;
                float size = radius * (0.0008f + random.nextFloat() * 0.0014f);
                b.vertex(m, x - size, y, z).color(255, 255, 255, 200);
                b.vertex(m, x, y - size, z).color(255, 255, 255, 200);
                b.vertex(m, x + size, y, z).color(255, 255, 255, 200);
                b.vertex(m, x, y + size, z).color(255, 255, 255, 200);
            }
        }
    }

    private static double elevation(int ring) {
        return Math.toRadians(-10 + 100.0 * ring / RING);
    }

    private static void vertex(VertexConsumer b, Matrix4f m, float radius, double turn, int r, int s) {
        double el = elevation(r), az = Math.PI * 2 * s / SEG + turn;
        int argb = COLORS[r][s % SEG];
        b.vertex(m, (float) (Math.cos(el) * Math.cos(az)) * radius, (float) Math.sin(el) * radius,
                        (float) (Math.cos(el) * Math.sin(az)) * radius)
                .color(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24);
    }

    private static void build(int style, float power) {
        int[] p = PRESETS[style];
        for (int r = 0; r <= RING; r++) {
            double el = elevation(r);
            for (int s = 0; s <= SEG; s++) {
                double az = Math.PI * 2 * s / SEG;
                double x = Math.cos(el) * Math.cos(az), y = Math.sin(el), z = Math.cos(el) * Math.sin(az);
                float a = smooth(fbm(x * 2.2, y * 4.5, z * 2.2), 0.42, 0.72) * power;
                float d = smooth(fbm(x * 3.1 + 9, y * 6 + 3, z * 3.1), 0.48, 0.75) * power;
                if (style == 2) { // zachod: poziome smugi przy horyzoncie
                    a = smooth(fbm(x * 2, y * 12, z * 2), 0.4, 0.7) * power;
                    d = smooth(y, 0.15, 0.9);
                } else if (style == 3) { // zorza: pionowe zaslony
                    float band = smooth(fbm(x * 6, y * 0.8, z * 6), 0.45, 0.7) * power;
                    a = band * smooth(y, 0.1, 0.35) * (1 - smooth(y, 0.45, 0.8));
                    d = band * smooth(y, 0.35, 0.6) * (1 - smooth(y, 0.65, 0.95));
                }
                int rgb = mix(mix(p[0], p[1], a), p[2], d * 0.85f);
                int alpha = (int) (255 * smooth(el, -0.17, 0.2));
                COLORS[r][s] = alpha << 24 | rgb;
            }
        }
    }

    private static int mix(int from, int to, float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 0xFF, b = to >> shift & 0xFF;
            out |= (int) (a + (b - a) * t) << shift;
        }
        return out;
    }

    private static float smooth(double v, double from, double to) {
        double t = Math.max(0, Math.min(1, (v - from) / (to - from)));
        return (float) (t * t * (3 - 2 * t));
    }

    private static double fbm(double x, double y, double z) {
        return noise(x, y, z) * 0.55 + noise(x * 2.1, y * 2.1, z * 2.1) * 0.3 + noise(x * 4.3, y * 4.3, z * 4.3) * 0.15;
    }

    private static double noise(double x, double y, double z) {
        int ix = MathHelper.floor(x), iy = MathHelper.floor(y), iz = MathHelper.floor(z);
        double fx = smooth(x - ix, 0, 1), fy = smooth(y - iy, 0, 1), fz = smooth(z - iz, 0, 1), sum = 0;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1, dy = i >> 1 & 1, dz = i >> 2;
            int h = (ix + dx) * 374761393 + (iy + dy) * 668265263 + (iz + dz) * 1274126177;
            h = (h ^ (h >>> 13)) * 1103515245;
            sum += ((h >>> 8) & 0xFFFF) / 65535.0
                    * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
        }
        return sum;
    }
}
