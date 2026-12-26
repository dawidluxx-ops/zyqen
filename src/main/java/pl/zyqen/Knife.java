package pl.zyqen;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Noz 3D z klockow (tylko wyglad): wyciaganie, ogladanie i ciecie. */
public class Knife {
    public static final String[] TYPES = {"Karambit", "Motylek"};
    public static final String[] SKINS = {"Fade", "Stal", "Doppler", "Złoty"};
    private static final int[][] COLORS = {{0xFFD23F, 0xFF6F91, 0xA64DFF, 0x4D7CFF},
            {0xB9C0CC, 0xD5DBE5, 0xEEF2F8}, {0x2A1060, 0x5A1E9A, 0xE0409A}, {0xC9921E, 0xFFC940, 0xFFE9A0}};
    private static final Identifier WHITE = Identifier.of("zyqenvisuals", "white.png");
    private static final int GRIP = 0x2A2233, METAL = 0x8D8D99;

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

    private static void karambit(MatrixStack m, OrderedRenderCommandQueue q, int light, int[] skin,
                                 float draw, float look) {
        // krecenie wokol pierscienia
        m.translate(0f, -6f, 0f);
        turn(m, RotationAxis.POSITIVE_Z, (1f - draw) * 720f + (look < 1f ? look * look * (3 - 2 * look) * 1080f : 0f));
        m.translate(0f, 6f, 0f);

        for (int i = 0; i < 12; i++) { // pierscien
            double a = Math.PI * 2 * i / 12;
            box(m, q, light, (float) Math.cos(a) * 2.6f, -6f + (float) Math.sin(a) * 2.6f, 1.6f, 1.6f, 1.6f,
                    (float) Math.toDegrees(a), METAL);
        }
        for (int i = 0; i < 5; i++) { // rekojesc
            box(m, q, light, 0f, -2.4f + i * 2f, 3f, 2f, 2f, 0f, i % 2 == 0 ? GRIP : 0x4A3A60);
        }
        float x = 0f, y = 7f, angle = 0f;
        for (int i = 0; i < 12; i++) { // zakrzywione ostrze
            float t = i / 11f;
            angle -= 2f + t * 14f;
            float rad = (float) Math.toRadians(angle);
            x += -MathHelper.sin(rad) * 1.4f;
            y += MathHelper.cos(rad) * 1.4f;
            box(m, q, light, x, y, 4.4f * (1f - t * 0.85f), 1.9f, 1.1f - t * 0.6f, angle,
                    skin[Math.min(skin.length - 1, (int) (t * skin.length))]);
        }
    }

    private static void butterfly(MatrixStack m, OrderedRenderCommandQueue q, int light, int[] skin,
                                  float draw, float look) {
        float a = (1f - draw) * 360f;
        float b = (1f - MathHelper.clamp(draw * 1.6f - 0.6f, 0f, 1f)) * -180f;
        if (look < 1f) {
            a = MathHelper.sin(look * (float) Math.PI * 4f) * 180f;
            b = look * 720f;
        }
        for (int i = 0; i < 10; i++) { // ostrze
            float t = i / 9f;
            box(m, q, light, 0f, 2f + i * 1.6f, 2.8f * (i < 7 ? 1f : 1f - (i - 6) * 0.28f), 1.6f, 0.7f, 0f,
                    skin[Math.min(skin.length - 1, (int) (t * skin.length))]);
        }
        handle(m, q, light, -0.9f, a);
        handle(m, q, light, 0.9f, b);
    }

    private static void handle(MatrixStack m, OrderedRenderCommandQueue q, int light, float x, float angle) {
        m.push();
        m.translate(x, 1f, x * 0.4f);
        turn(m, RotationAxis.POSITIVE_Z, angle);
        for (int i = 0; i < 6; i++) {
            box(m, q, light, 0f, -1f - i * 1.8f, 1.5f, 1.8f, 1.4f, 0f, i == 0 || i == 5 ? METAL : GRIP);
        }
        m.pop();
    }

    private static void turn(MatrixStack m, RotationAxis axis, float degrees) {
        m.multiply(axis.rotationDegrees(degrees));
    }

    private static final float[][] CORNERS = {{-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
            {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}};
    // cztery rogi i normalna kazdej sciany
    private static final int[][] FACES = {{0, 3, 2, 1, 0, 0, -1}, {4, 5, 6, 7, 0, 0, 1}, {0, 4, 7, 3, -1, 0, 0},
            {1, 2, 6, 5, 1, 0, 0}, {0, 1, 5, 4, 0, -1, 0}, {3, 7, 6, 2, 0, 1, 0}};

    private static void box(MatrixStack m, OrderedRenderCommandQueue queue, int light, float x, float y,
                            float w, float h, float d, float angle, int rgb) {
        m.push();
        m.translate(x, y, 0f);
        turn(m, RotationAxis.POSITIVE_Z, angle);
        queue.submitCustom(m, RenderLayers.entitySolid(WHITE), (entry, buffer) -> {
            for (int[] f : FACES) {
                for (int i = 0; i < 4; i++) {
                    float[] p = CORNERS[f[i]];
                    buffer.vertex(entry, p[0] * w / 2, p[1] * h / 2, p[2] * d / 2)
                            .color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255)
                            .texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(light)
                            .normal(entry, f[4], f[5], f[6]);
                }
            }
        });
        m.pop();
    }
}
