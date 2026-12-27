package pl.zyqen;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Noz 3D z klockow (tylko wyglad): wyciaganie, ogladanie i ciecie. */
public class Knife {
    public static final String[] TYPES = {"Karambit", "Motylek"};
    private static long drawn, lastSeen, inspected;

    public static void inspect() {
        inspected = System.currentTimeMillis();
    }

    private static final long DRAW = 320, LOOK = 2300;
    private static float draw, look, hold, ease, slash;

    /** Liczy faze animacji i rusza cala reke razem z nozem. */
    public static void begin(MatrixStack matrices, float side, float swing) {
        long now = System.currentTimeMillis();
        // jesli noza chwile nie bylo widac, to wlasnie go wyciagamy
        if (now - lastSeen > 150) {
            drawn = now;
            inspected = 0;
        }
        lastSeen = now;
        if (swing > 0.01f) inspected = 0; // cios przerywa ogladanie
        draw = MathHelper.clamp((now - drawn) / (float) DRAW, 0f, 1f);
        look = MathHelper.clamp((now - inspected) / (float) LOOK, 0f, 1f);
        // wyciagniecie z lekkim przestrzeleniem
        float t = draw - 1f;
        ease = 1f + 2.6f * t * t * t + 1.6f * t * t;
        // ogladanie: szybko w gore, przytrzymanie, szybko z powrotem
        hold = look >= 1f ? 0f : smooth(look / 0.12f) * smooth((1f - look) / 0.14f);
        slash = MathHelper.sin(MathHelper.sqrt(swing) * (float) Math.PI);
        matrices.translate(side * (-hold * 0.22f - slash * 0.12f), -(1f - ease) * 0.6f + hold * 0.14f, 0f);
    }

    private static float smooth(float v) {
        float t = MathHelper.clamp(v, 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    public static void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                              float side, float swing, float equip) {
        Config c = ZyqenVisuals.config;
        float sway = hold * MathHelper.sin(System.currentTimeMillis() / 320f) * 9f;

        matrices.push();
        matrices.translate(side * (c.knifeX - slash * 0.3f), c.knifeY - equip * 0.6f + slash * 0.08f, -0.75f);
        turn(matrices, RotationAxis.POSITIVE_X, -slash * 80f);
        turn(matrices, RotationAxis.POSITIVE_Y, side * (-20f + hold * 20f + sway));
        // po skosie, ostrzem w lewo, jak w BK Client; przy ogladaniu prawie pionowo
        turn(matrices, RotationAxis.POSITIVE_Z, side * (42f - hold * 35f + slash * 50f));
        float scale = 0.022f * c.knifeSize;
        matrices.scale(scale * side, scale, scale);
        if (swing > 0.03f && swing < 0.75f) trail(matrices, queue, swing);

        boolean butterfly = Math.floorMod(c.knifeType, TYPES.length) == 1;
        // krecenie wokol punktu trzymania
        float spin = (1f - smooth(draw)) * 360f + spins(look) * (butterfly ? 2f : 1f);
        matrices.translate(0f, -6.2f, 0f);
        turn(matrices, RotationAxis.POSITIVE_Z, spin);
        matrices.translate(0f, 6.2f, 0f);
        KnifeModel.get(butterfly ? "butterfly" : "karambit")
                .draw(matrices, queue, light, c.knifeGlow ? ZyqenVisuals.color() : -1);
        matrices.pop();
    }

    private static void turn(MatrixStack m, RotationAxis axis, float degrees) {
        m.multiply(axis.rotationDegrees(degrees));
    }

    /** Jeden szybki obrot na poczatku ogladania i jeden na koncu. */
    private static float spins(float t) {
        if (t >= 1f) return 0f;
        return smooth(t / 0.16f) * 360f + smooth((t - 0.84f) / 0.16f) * 360f;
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
}
