package pl.zyqen;

import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

/** Miekka luna jak od pochodni: elipsa gasnaca do zera, bez zadnej obwodki. */
public class Glow {
    private static final float[] RADIUS = {0f, 0.3f, 0.55f, 0.78f, 1f};
    private static final float[] STRENGTH = {1f, 0.68f, 0.32f, 0.09f, 0f};
    private static final int SEGMENTS = 28;

    public static void draw(VertexConsumer b, Matrix4f m, float cx, float cy, float rx, float ry, int rgb, float alpha) {
        for (int ring = 0; ring < RADIUS.length - 1; ring++) {
            for (int s = 0; s < SEGMENTS; s++) {
                double a0 = Math.PI * 2 * s / SEGMENTS, a1 = Math.PI * 2 * (s + 1) / SEGMENTS;
                point(b, m, cx, cy, rx, ry, a0, ring, rgb, alpha);
                point(b, m, cx, cy, rx, ry, a0, ring + 1, rgb, alpha);
                point(b, m, cx, cy, rx, ry, a1, ring + 1, rgb, alpha);
                point(b, m, cx, cy, rx, ry, a1, ring, rgb, alpha);
            }
        }
    }

    private static void point(VertexConsumer b, Matrix4f m, float cx, float cy, float rx, float ry,
                              double angle, int ring, int rgb, float alpha) {
        b.vertex(m, cx + (float) Math.cos(angle) * rx * RADIUS[ring], cy + (float) Math.sin(angle) * ry * RADIUS[ring], 0f)
                .color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, (int) (alpha * STRENGTH[ring]));
    }
}
