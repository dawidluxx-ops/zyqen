package pl.zyqen;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class ZyqenVisuals implements ClientModInitializer {
    public static Config config;
    private static LivingEntity target;
    private static long lastHit;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Zyqen Visuals - menu", GLFW.GLFW_KEY_RIGHT_SHIFT, "Zyqen Visuals"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) client.setScreen(new MenuScreen());
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity living) {
                target = living;
                lastHit = System.currentTimeMillis();
                if (config.sound) playSound();
            }
            return ActionResult.PASS;
        });

        WorldRenderEvents.AFTER_ENTITIES.register(ZyqenVisuals::render);
    }

    public static void playSound() {
        SoundEvent event = switch (config.soundType) {
            case 1 -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
            case 2 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            case 3 -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
            default -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
        };
        MinecraftClient.getInstance().getSoundManager()
                .play(PositionedSoundInstance.master(event, config.pitch, config.volume));
    }

    public static int color() {
        float hue = config.rainbow ? (System.currentTimeMillis() % 4000) / 4000f : config.hue;
        return MathHelper.hsvToRgb(hue % 1f, 0.8f, 1f);
    }

    // Aura: 3 smugi wirujace wokol celu. Test glebi wlaczony, wiec nie widac jej przez sciany.
    private static void render(WorldRenderContext ctx) {
        long now = System.currentTimeMillis();
        if (!config.aura || target == null || !target.isAlive() || target.isInvisible()
                || target.getWorld() != ctx.world() || now - lastHit > 5000) return;

        Vec3d pos = target.getLerpedPos(ctx.tickCounter().getTickDelta(false))
                .subtract(ctx.camera().getPos());
        MatrixStack matrices = ctx.matrixStack();
        VertexConsumer buffer = ctx.consumers().getBuffer(RenderLayer.getDebugQuads());
        int rgb = color();
        double time = (now % 100000) / 1000.0;
        float radius = target.getWidth() * 0.9f;

        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < 24; i++) {
                double angle = time * 4 + strand * Math.PI * 2 / 3 - i * 0.09;
                double wave = Math.sin(time * 2 + strand * 2 - i * 0.06);
                double x = pos.x + Math.cos(angle) * radius;
                double y = pos.y + target.getHeight() * (0.5 + 0.4 * wave);
                double z = pos.z + Math.sin(angle) * radius;
                float fade = 1f - i / 24f;

                matrices.push();
                matrices.translate(x, y, z);
                matrices.multiply(ctx.camera().getRotation());
                Matrix4f m = matrices.peek().getPositionMatrix();
                quad(buffer, m, 0.11f * fade, 0f, rgb, (int) (60 * fade));
                quad(buffer, m, 0.045f * fade, 0.001f, rgb, (int) (230 * fade));
                matrices.pop();
            }
        }
    }

    private static void quad(VertexConsumer b, Matrix4f m, float s, float z, int rgb, int a) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, bl = rgb & 255;
        b.vertex(m, -s, 0, z).color(r, g, bl, a);
        b.vertex(m, 0, -s, z).color(r, g, bl, a);
        b.vertex(m, s, 0, z).color(r, g, bl, a);
        b.vertex(m, 0, s, z).color(r, g, bl, a);
    }
}
