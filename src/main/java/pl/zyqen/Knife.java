package pl.zyqen;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Noz 3D z klockow (tylko wyglad): wyciaganie, ogladanie i ciecie. */
public class Knife {
    public static final String[] TYPES = {"Karambit", "Motylek"};
    public static final String[] SKINS = {"Gamma Doppler", "Fade", "Stal", "Doppler", "Złoty"};
    // przejscia kolorow kazdego skina
    private static final int[][] COLORS = {
            {0x03140E, 0x07603A, 0x12D670, 0x8CFFB8, 0x0B9E95, 0x04301F},
            {0xFFD23F, 0xFF6F91, 0xA64DFF, 0x4D7CFF}, {0x8A919E, 0xD5DBE5, 0xEEF2F8},
            {0x12081F, 0x5A1E9A, 0xE0409A, 0x2A1060}, {0x8A6010, 0xFFC940, 0xFFE9A0}};
    private static final int BLACK = 0x141418;

    private static long drawn, lastSeen, inspected;

    public static void inspect() {
        inspected = System.currentTimeMillis();
    }

    public static void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                              float side, float swing, float equip) {
        Config c = ZyqenVisuals.config;
        long now = System.currentTimeMillis();
        // jesli noza chwile nie bylo widac, to wlasnie go wyciagamy
        if (now - lastSeen > 150) {
            drawn = now;
            inspected = 0;
        }
        lastSeen = now;
        float draw = MathHelper.clamp((now - drawn) / 700f, 0f, 1f);
        float look = MathHelper.clamp((now - inspected) / 2200f, 0f, 1f);
        float ease = 1f - (1f - draw) * (1f - draw) * (1f - draw);
        float hold = look < 1f ? MathHelper.sin(look * (float) Math.PI) : 0f;
        float cut = MathHelper.sin(MathHelper.sqrt(swing) * (float) Math.PI);

        matrices.push();
        matrices.translate(side * (c.knifeX - hold * 0.2f - cut * 0.25f),
                c.knifeY - (1f - ease) * 0.7f - equip * 0.6f + hold * 0.12f, -0.75f);
        turn(matrices, RotationAxis.POSITIVE_X, -cut * 65f);
        turn(matrices, RotationAxis.POSITIVE_Y, side * (-20f + hold * 55f));
        turn(matrices, RotationAxis.POSITIVE_Z, side * (25f + cut * 30f));
        float scale = 0.022f * c.knifeSize;
        matrices.scale(scale * side, scale, scale);

        int[] skin = COLORS[Math.floorMod(c.knifeSkin, SKINS.length)];
        if (Math.floorMod(c.knifeType, TYPES.length) == 0) {
            karambit(matrices, queue, light, skin, ease, look);
        } else {
            butterfly(matrices, queue, light, skin, draw, look);
        }
        matrices.pop();
    }

    // karambit: gladkie wygiete ostrze, czarna raczka i zielone kolko
    private static final KnifeShape KARAMBIT = new KnifeShape(new float[][]{
            {-1.5f, -3.6f, 1.5f, -3.5f, 2.3f, -0.5f, 1.8f, 2.5f, 2.2f, 5.5f, 1.9f, 8.6f, -1.9f, 8.6f, -1.5f, 5f, -1.9f, 2f, -1.2f, -1f},
            {-2f, 8f, 1.9f, 8f, 2.6f, 11f, 4.2f, 15f, 7.2f, 18.6f, 14f, 21f, 14f, 21f, 14f, 21f, 7.2f, 21.8f,
                    2.6f, 20f, -0.4f, 16f, -1.7f, 12f}},
            new float[]{0f, -6.2f, 3.7f, 2f}, new float[][]{{0.2f, 0.6f, 0.55f}, {0.3f, 5.6f, 0.55f}});
    private static final KnifeShape BLADE = new KnifeShape(new float[][]{
            {-1.4f, 1f, 1.4f, 1f, 1.9f, 5f, 1.7f, 11f, 1.8f, 15f, 0.4f, 22f, 0.4f, 22f, 0.4f, 22f, -1.2f, 17f, -1.5f, 11f, -1.3f, 4f}},
            null, new float[][]{{0.1f, 10f, 0.45f}, {0.1f, 13f, 0.45f}});
    private static final KnifeShape HANDLE = new KnifeShape(new float[][]{
            {-1.1f, 0.6f, 1.1f, 0.6f, 1.3f, -3f, 1f, -11f, 0f, -12.4f, -1f, -11f, -1.3f, -3f}},
            null, new float[][]{{0f, -2.5f, 0.55f}, {0f, -5f, 0.55f}, {0f, -7.5f, 0.55f}, {0f, -10f, 0.55f}});

    /** Wzor jak na Gamma Dopplerze: plynne smugi kolorow. */
    private static int swirl(int[] stops, float x, float y) {
        double u = x * 0.45 + 1.7 * Math.sin(y * 0.22), v = y * 0.3 + 1.5 * Math.sin(x * 0.5);
        double t = MathHelper.clamp((Math.sin(u + v * 0.7) + Math.sin(v * 1.3 - u * 0.5)) / 3.6 + 0.5, 0.0, 0.999);
        double at = t * (stops.length - 1);
        int i = (int) at;
        return mix(stops[i], stops[i + 1], (float) (at - i));
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = a >> shift & 0xFF, to = b >> shift & 0xFF;
            out |= (int) (from + (to - from) * t) << shift;
        }
        return out;
    }

    private static int shine(int rgb, boolean rim) {
        return rim ? mix(rgb, 0xE8FFF4, 0.6f) : rgb; // jasny szlif
    }

    private static void karambit(MatrixStack m, OrderedRenderCommandQueue q, int light, int[] skin,
                                 float draw, float look) {
        m.translate(0f, -6.2f, 0f);
        turn(m, RotationAxis.POSITIVE_Z, (1f - draw) * 720f + (look < 1f ? look * look * (3 - 2 * look) * 1080f : 0f));
        m.translate(0f, 6.2f, 0f);
        KARAMBIT.draw(m, q, light, (x, y, rim) -> {
            boolean ring = x * x + (y + 6.2f) * (y + 6.2f) < 15f;
            return shine(ring || y >= 8.2f ? swirl(skin, x, y) : BLACK, rim);
        }, glow(skin));
    }

    private static void butterfly(MatrixStack m, OrderedRenderCommandQueue q, int light, int[] skin,
                                  float draw, float look) {
        float a = (1f - draw) * 360f;
        float b = (1f - MathHelper.clamp(draw * 1.6f - 0.6f, 0f, 1f)) * -180f;
        if (look < 1f) {
            a = MathHelper.sin(look * (float) Math.PI * 4f) * 180f;
            b = look * 720f;
        }
        BLADE.draw(m, q, light, (x, y, rim) -> shine(swirl(skin, x, y), rim), glow(skin));
        for (int side = 0; side < 2; side++) {
            m.push();
            m.translate(side == 0 ? -1f : 1f, 1f, side == 0 ? -0.8f : 0.8f);
            turn(m, RotationAxis.POSITIVE_Z, side == 0 ? a : b);
            HANDLE.draw(m, q, light, (x, y, rim) -> rim ? swirl(skin, x, y) : BLACK, glow(skin));
            m.pop();
        }
    }

    private static int glow(int[] skin) {
        return ZyqenVisuals.config.knifeGlow ? skin[skin.length / 2] : -1;
    }

    private static void turn(MatrixStack m, RotationAxis axis, float degrees) {
        m.multiply(axis.rotationDegrees(degrees));
    }
}
