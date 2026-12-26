package pl.zyqen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Gladki ksztalt z obrysu: drobna siatka, grubosc 3D i swiecaca obwodka. */
public class KnifeShape {
    private static final float STEP = 0.25f;
    private static final int HALO = 8;
    private static final Identifier WHITE = Identifier.of("zyqenvisuals", "white.png");

    // prostokat x0,x1,y0,y1 i rodzaj: 0 srodek, 1 krawedz, 2.. odleglosc od noza
    private final List<float[]> body = new ArrayList<>();
    private final List<float[]> halo = new ArrayList<>();

    /** polygons: kolejne x,y; ring: {x,y,promien zewnetrzny,wewnetrzny} albo null; holes: {x,y,promien}. */
    public KnifeShape(float[][] polygons, float[] ring, float[][] holes) {
        float minX = -16, minY = -20;
        polygons = java.util.Arrays.stream(polygons).map(KnifeShape::smooth).toArray(float[][]::new);
        int w = (int) (34 / STEP), h = (int) (48 / STEP);
        int[][] distance = new int[h][w];
        boolean[][] solid = new boolean[h][w];
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                float x = minX + (i + 0.5f) * STEP, y = minY + (j + 0.5f) * STEP;
                for (float[] p : polygons) solid[j][i] |= inside(p, x, y);
                if (ring != null) {
                    double r = Math.hypot(x - ring[0], y - ring[1]);
                    if (r < ring[3]) solid[j][i] = false;
                    else if (r < ring[2]) solid[j][i] = true;
                }
                for (float[] hole : holes) {
                    if (Math.hypot(x - hole[0], y - hole[1]) < hole[2]) solid[j][i] = false;
                }
            }
        }
        for (int d = 1; d <= HALO; d++) {
            for (int j = 1; j < h - 1; j++) {
                for (int i = 1; i < w - 1; i++) {
                    if (solid[j][i] || distance[j][i] != 0) continue;
                    if (d == 1 ? solid[j][i - 1] || solid[j][i + 1] || solid[j - 1][i] || solid[j + 1][i]
                            : distance[j][i - 1] == d - 1 || distance[j][i + 1] == d - 1
                            || distance[j - 1][i] == d - 1 || distance[j + 1][i] == d - 1) {
                        distance[j][i] = d;
                    }
                }
            }
        }
        // odleglosc od krawedzi w glab noza: z niej powstaje szlif
        float[][] deep = new float[h][w];
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) deep[j][i] = solid[j][i] ? 100f : 0f;
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int n = 0; n < h * w; n++) {
                int at = pass == 0 ? n : h * w - 1 - n, i = at % w, j = at / w, d = pass == 0 ? -1 : 1;
                if (i < 1 || j < 1 || i >= w - 1 || j >= h - 1 || !solid[j][i]) continue;
                deep[j][i] = Math.min(deep[j][i], Math.min(
                        Math.min(deep[j][i + d] + 1f, deep[j + d][i] + 1f),
                        Math.min(deep[j + d][i - 1] + 1.4f, deep[j + d][i + 1] + 1.4f)));
            }
        }
        for (int j = 1; j < h - 1; j++) {
            for (int i = 1; i < w - 1; i++) {
                if (distance[j][i] > 0) {
                    halo.add(new float[]{minX + i * STEP, minX + (i + 1) * STEP, minY + j * STEP,
                            minY + (j + 1) * STEP, distance[j][i]});
                }
                if (!solid[j][i]) continue;
                boolean outline = !solid[j][i - 1] || !solid[j][i + 1] || !solid[j - 1][i] || !solid[j + 1][i];
                body.add(new float[]{minX + i * STEP, minX + (i + 1) * STEP, minY + j * STEP, minY + (j + 1) * STEP,
                        deep[j][i] * STEP < 0.5f ? 1 : 0, thick(deep, i, j), thick(deep, i + 1, j),
                        thick(deep, i + 1, j + 1), thick(deep, i, j + 1), outline ? 1 : 0});
            }
        }
    }

    /** Polowa grubosci w rogu siatki: ostra krawedz, gruby grzbiet. */
    private static float thick(float[][] deep, int i, int j) {
        float d = (deep[j][i] + deep[j - 1][i] + deep[j][i - 1] + deep[j - 1][i - 1]) / 4f * STEP;
        return 0.04f + Math.min(1f, d / 1.3f) * 1.25f;
    }

    /** Zaokragla obrys (krzywa Catmulla-Roma); powtorzony punkt daje ostry czubek. */
    private static float[] smooth(float[] p) {
        int n = p.length / 2, parts = 8;
        float[] out = new float[n * parts * 2];
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < parts; k++) {
                float t = k / (float) parts;
                for (int axis = 0; axis < 2; axis++) {
                    float a = p[((i + n - 1) % n) * 2 + axis], b = p[i * 2 + axis];
                    float c = p[((i + 1) % n) * 2 + axis], d = p[((i + 2) % n) * 2 + axis];
                    out[(i * parts + k) * 2 + axis] = 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t
                            + (3 * b - a - 3 * c + d) * t * t * t);
                }
            }
        }
        return out;
    }

    /** Kolor w danym punkcie noza. */
    public interface Paint {
        int at(float x, float y, boolean rim);
    }

    private static boolean inside(float[] p, float x, float y) {
        boolean in = false;
        for (int i = 0, j = p.length - 2; i < p.length; j = i, i += 2) {
            if ((p[i + 1] > y) != (p[j + 1] > y)
                    && x < (p[j] - p[i]) * (y - p[i + 1]) / (p[j + 1] - p[i + 1]) + p[i]) {
                in = !in;
            }
        }
        return in;
    }

    public void draw(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, Paint paint, int glow) {
        queue.submitCustom(matrices, RenderLayers.entitySolid(WHITE), (entry, buffer) -> {
            for (float[] r : body) {
                boolean rim = r[4] == 1;
                // nachylenie scian daje odblaski na szlifie
                float sx = (r[6] - r[5]) / STEP, sy = (r[8] - r[5]) / STEP;
                float len = (float) Math.sqrt(sx * sx + sy * sy + 1);
                float nx = -sx / len, ny = -sy / len, nz = 1 / len;
                float[][] faces = {
                        {r[0], r[2], r[5], r[1], r[2], r[6], r[1], r[3], r[7], r[0], r[3], r[8], nx, ny, nz},
                        {r[0], r[3], -r[8], r[1], r[3], -r[7], r[1], r[2], -r[6], r[0], r[2], -r[5], nx, ny, -nz},
                        {r[0], r[2], -r[5], r[0], r[2], r[5], r[0], r[3], r[8], r[0], r[3], -r[8], -1, 0, 0},
                        {r[1], r[3], -r[7], r[1], r[3], r[7], r[1], r[2], r[6], r[1], r[2], -r[6], 1, 0, 0},
                        {r[0], r[3], r[8], r[1], r[3], r[7], r[1], r[3], -r[7], r[0], r[3], -r[8], 0, 1, 0},
                        {r[0], r[2], -r[5], r[1], r[2], -r[6], r[1], r[2], r[6], r[0], r[2], r[5], 0, -1, 0}};
                int count = r[9] == 1 ? 6 : 2;
                for (int face = 0; face < count; face++) {
                    float[] f = faces[face];
                    for (int v = 0; v < 12; v += 3) {
                        int rgb = paint.at(f[v], f[v + 1], rim);
                        buffer.vertex(entry, f[v], f[v + 1], f[v + 2])
                                .color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255)
                                .texture(0.5f, 0.5f).overlay(OverlayTexture.DEFAULT_UV).light(light)
                                .normal(entry, f[12], f[13], f[14]);
                    }
                }
            }
        });
        if (glow < 0) return;
        queue.submitCustom(matrices, RenderLayers.lightning(), (entry, buffer) -> {
            for (float[] r : halo) {
                float fade = 1f - (r[4] - 1f) / HALO;
                int alpha = (int) (210 * fade * fade);
                float[] c = {r[0], r[2], r[1], r[2], r[1], r[3], r[0], r[3]};
                for (int v = 0; v < 8; v += 2) {
                    buffer.vertex(entry, c[v], c[v + 1], 0f).color(glow >> 16 & 0xFF, glow >> 8 & 0xFF, glow & 0xFF, alpha);
                }
                for (int v = 6; v >= 0; v -= 2) {
                    buffer.vertex(entry, c[v], c[v + 1], 0f).color(glow >> 16 & 0xFF, glow >> 8 & 0xFF, glow & 0xFF, alpha);
                }
            }
        });
    }
}
