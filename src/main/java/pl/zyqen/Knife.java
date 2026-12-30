package pl.zyqen;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Reka z nozem jak w grach: wysoko trzymany, z animacjami i mgla. Tylko wyglad. */
public class Knife {
    public static final String[] TYPES = {"Karambit", "Motylek"};
    private static final long DRAW = 450, LOOK = 2600;
    private static long drawn, lastSeen, inspected;

    public static void inspect() {
        inspected = System.currentTimeMillis();
    }

    private static float smooth(float v) {
        float t = MathHelper.clamp(v, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    public static void render(AbstractClientPlayerEntity player, MatrixStack matrices, OrderedRenderCommandQueue queue,
                              int light, float side, float swing, float equip) {
        Config c = ZyqenVisuals.config;
        long now = System.currentTimeMillis();
        // jesli noza chwile nie bylo widac, to wlasnie go wyciagamy
        if (now - lastSeen > 150) {
            drawn = now;
            inspected = 0;
        }
        lastSeen = now;
        if (swing > 0.01f) inspected = 0; // cios przerywa ogladanie

        float draw = MathHelper.clamp((now - drawn) / (float) DRAW, 0f, 1f);
        float out = 1f - (1f - draw) * (1f - draw) * (1f - draw);
        float look = MathHelper.clamp((now - inspected) / (float) LOOK, 0f, 1f);
        float move = look >= 1f ? 0f : smooth(look / 0.16f) * smooth((1f - look) / 0.16f);
        float toss = MathHelper.clamp((look - 0.46f) / 0.28f, 0f, 1f);
        float lift = MathHelper.sin(toss * (float) Math.PI);
        float slash = MathHelper.sin(MathHelper.sqrt(swing) * (float) Math.PI);
        float breathe = MathHelper.sin((now % 100000L) / 650f) * 0.006f;

        // gdzie jest piesc
        Vector3f hand = new Vector3f(side * (c.handX - move * 0.14f - slash * 0.2f),
                c.handY + breathe - (1f - out) * 0.55f - equip * 0.5f - slash * 0.05f,
                -0.75f - slash * 0.08f);
        arm(player, matrices, queue, light, side, hand);

        // obrot noza
        float spin = (1f - out) * 720f;
        if (look < 1f) {
            spin += smooth(look / 0.2f) * 360f + smooth(toss) * 720f + smooth((look - 0.84f) / 0.16f) * 360f;
        }
        boolean butterfly = Math.floorMod(c.knifeType, TYPES.length) == 1;
        float yaw = side * (-18f + move * MathHelper.sin(look * 7.5f) * 38f);
        float roll = side * ((butterfly ? 20f : 10f) - move * 6f + slash * 65f);

        matrices.push();
        matrices.translate(hand.x, hand.y + lift * 0.2f, hand.z);
        turn(matrices, RotationAxis.POSITIVE_X, -slash * 65f);
        turn(matrices, RotationAxis.POSITIVE_Y, yaw);
        turn(matrices, RotationAxis.POSITIVE_Z, roll);
        turn(matrices, RotationAxis.POSITIVE_Z, side * (butterfly ? -spin : spin));
        float scale = 0.0145f * c.knifeSize;
        matrices.scale(scale * side, scale, scale);
        matrices.translate(0f, 6.2f, 0f); // obrot wokol miejsca, za ktore trzyma reka
        if (swing > 0.03f && swing < 0.75f) trail(matrices, queue, swing);
        KnifeModel.get(butterfly ? "butterfly" : "karambit")
                .draw(matrices, queue, light, c.knifeGlow ? ZyqenVisuals.color() : -1);
        matrices.pop();

        if (c.knifeMist) mist(matrices, queue, side, hand, now);
    }

    /** Reka ze skorka gracza, od prawego dolnego rogu ekranu do piesci. */
    private static void arm(AbstractClientPlayerEntity player, MatrixStack m, OrderedRenderCommandQueue queue,
                            int light, float side, Vector3f hand) {
        if (player.isInvisible()) return;
        Identifier skin = player.getSkin().body().texturePath();
        Vector3f down = new Vector3f(side * 1.05f, -0.72f, -0.55f).sub(hand);
        float length = down.length();
        m.push();
        m.translate(hand.x, hand.y, hand.z);
        m.multiply(new Quaternionf().rotationTo(new Vector3f(0f, -1f, 0f), down.normalize()));
        box(m, queue, skin, light, 0.055f, 0.045f, length, 16); // skora
        box(m, queue, skin, light, 0.059f, 0.049f, length, 32); // rekaw ze skorki
        m.pop();
    }

    private static void box(MatrixStack m, OrderedRenderCommandQueue queue, Identifier skin, int light,
                            float half, float top, float length, int v) {
        queue.submitCustom(m, RenderLayers.entityCutoutNoCull(skin), (entry, buffer) -> {
            float a = half, t = top, b = -length;
            int s = v + 4;
            // cztery rogi, obszar na skorce (u0, v0, u1, v1) i normalna
            float[][] faces = {
                    {-a, t, a, a, t, a, a, b, a, -a, b, a, 44, s + 12, 48, s, 0, 0, 1},
                    {a, t, -a, -a, t, -a, -a, b, -a, a, b, -a, 52, s + 12, 56, s, 0, 0, -1},
                    {-a, t, -a, -a, t, a, -a, b, a, -a, b, -a, 40, s + 12, 44, s, -1, 0, 0},
                    {a, t, a, a, t, -a, a, b, -a, a, b, a, 48, s + 12, 52, s, 1, 0, 0},
                    {-a, t, -a, a, t, -a, a, t, a, -a, t, a, 48, v, 52, v + 4, 0, 1, 0}};
            for (float[] f : faces) {
                float[][] uv = {{f[12], f[13]}, {f[14], f[13]}, {f[14], f[15]}, {f[12], f[15]}};
                for (int i = 0; i < 4; i++) {
                    buffer.vertex(entry, f[i * 3], f[i * 3 + 1], f[i * 3 + 2]).color(255, 255, 255, 255)
                            .texture(uv[i][0] / 64f, uv[i][1] / 64f).overlay(OverlayTexture.DEFAULT_UV).light(light)
                            .normal(entry, f[16], f[17], f[18]);
                }
            }
        });
    }

    /** Kleby mgly unoszace sie od reki i ostrza. */
    private static void mist(MatrixStack m, OrderedRenderCommandQueue queue, float side, Vector3f hand, long now) {
        int rgb = ZyqenVisuals.color();
        float time = (now % 100000L) / 1000f;
        for (int i = 0; i < 26; i++) {
            float phase = (time * 0.55f + i * 0.381f) % 1f;
            float along = i / 25f; // 0 = lokiec, 1 = czubek ostrza
            float x, y;
            if (along < 0.55f) {
                float t = 1f - along / 0.55f;
                x = hand.x + side * t * 0.42f;
                y = hand.y - t * 0.4f;
            } else {
                float t = (along - 0.55f) / 0.45f;
                x = hand.x - side * t * t * 0.17f;
                y = hand.y + t * 0.36f;
            }
            float alpha = MathHelper.sin(phase * (float) Math.PI) * 60f;
            float radius = 0.035f + phase * 0.06f;
            float cx = x + MathHelper.sin(time * 2f + i) * 0.025f * phase;
            float cy = y + phase * 0.14f;
            m.push();
            m.translate(cx, cy, hand.z - 0.05f);
            queue.submitCustom(m, RenderLayers.debugQuads(), (entry, buffer) ->
                    Glow.draw(buffer, entry.getPositionMatrix(), 0f, 0f, radius, radius * 1.5f, rgb, alpha));
            m.pop();
        }
    }

    /** Swietlista smuga za ostrzem przy ciosie. */
    private static void trail(MatrixStack m, OrderedRenderCommandQueue queue, float swing) {
        int rgb = ZyqenVisuals.color();
        float strength = MathHelper.sin(swing / 0.75f * (float) Math.PI);
        queue.submitCustom(m, RenderLayers.lightning(), (entry, buffer) -> {
            for (int i = 0; i < 14; i++) {
                float[][] corners = {arc(i, 11f), arc(i, 21f), arc(i + 1, 21f), arc(i + 1, 11f)};
                int alpha = (int) (150 * strength * (1f - i / 14f));
                for (int k = 0; k < 8; k++) { // obie strony
                    float[] p = corners[k < 4 ? k : 7 - k];
                    buffer.vertex(entry, p[0], p[1], 0f).color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, alpha);
                }
            }
        });
    }

    private static float[] arc(int i, float radius) {
        double a = Math.toRadians(70 - i * 6);
        return new float[]{(float) Math.cos(a) * radius, (float) Math.sin(a) * radius};
    }

    private static void turn(MatrixStack m, RotationAxis axis, float degrees) {
        m.multiply(axis.rotationDegrees(degrees));
    }
}
