package pl.zyqen;

import java.io.DataInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/** Model 3D noza z pliku: trojkaty z tekstura i gotowy obrys do obramowki. */
public class KnifeModel {
    private static final java.util.Map<String, KnifeModel> LOADED = new java.util.HashMap<>();

    public static KnifeModel get(String name) {
        return LOADED.computeIfAbsent(name, KnifeModel::new);
    }

    private static final Map<String, KnifeModel> LOADED = new HashMap<>();
    private final Identifier texture;
    private float[] vertices = new float[0];  // x y z u v nx ny nz
    private float[] halo = new float[0];      // x0 x1 y0 y1 odleglosc

    public static KnifeModel get(String name) {
        return LOADED.computeIfAbsent(name, KnifeModel::new);
    }

    private KnifeModel(String name) {
        texture = Identifier.of("zyqenvisuals", "textures/knife/" + name + ".png");
        String path = "/assets/zyqenvisuals/textures/knife/" + name + ".bin";
        try (InputStream raw = KnifeModel.class.getResourceAsStream(path);
             DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(raw))) {
            float[] v = new float[in.readInt() * 3 * 8];
            for (int i = 0; i < v.length; i++) v[i] = in.readFloat();
            float[] h = new float[in.readInt() * 5];
            for (int i = 0; i < h.length; i++) h[i] = in.readFloat();
            vertices = v;
            halo = h;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void draw(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int glow) {
        queue.submitCustom(matrices, RenderLayers.entityCutoutNoCull(texture), (entry, buffer) -> {
            for (int t = 0; t < vertices.length; t += 24) {
                // warstwa rysuje czworokaty, wiec ostatni rog trojkata powtarzamy
                for (int c = 0; c < 4; c++) {
                    int i = t + Math.min(c, 2) * 8;
                    buffer.vertex(entry, vertices[i], vertices[i + 1], vertices[i + 2])
                            .color(255, 255, 255, 255).texture(vertices[i + 3], vertices[i + 4])
                            .overlay(OverlayTexture.DEFAULT_UV).light(light)
                            .normal(entry, vertices[i + 5], vertices[i + 6], vertices[i + 7]);
                }
            }
        });
        if (glow < 0) return;
        queue.submitCustom(matrices, RenderLayers.lightning(), (entry, buffer) -> {
            int r = glow >> 16 & 0xFF, g = glow >> 8 & 0xFF, b = glow & 0xFF;
            for (int i = 0; i < halo.length; i += 5) {
                float fade = 1f - (halo[i + 4] - 1f) / 6f;
                int alpha = (int) (200 * fade * fade);
                float[] q = {halo[i], halo[i + 2], halo[i + 1], halo[i + 2], halo[i + 1], halo[i + 3], halo[i], halo[i + 3]};
                for (int k = 0; k < 8; k++) { // obie strony
                    int p = (k < 4 ? k : 7 - k) * 2;
                    buffer.vertex(entry, q[p], q[p + 1], 0f).color(r, g, b, alpha);
                }
            }
        });
    }
}
