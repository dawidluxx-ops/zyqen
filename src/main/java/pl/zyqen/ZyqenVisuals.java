package pl.zyqen;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class ZyqenVisuals implements ClientModInitializer {
    public static final String[] SOUNDS = {"Creamy keys", "Pop", "Bąbelek", "Drewno", "Klik", "XP", "Ametyst", "Strzała", "Dzwonek"};
    private static final String[] CUSTOM = {"creamy", "pop", "bubble", "wood", "click"};
    public static Config config;
    private static LivingEntity target;
    private static long lastHit;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding("Zyqen Visuals - menu", 344,
                KeyBinding.Category.create(Identifier.of("zyqenvisuals", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) client.setScreen(new MenuScreen());
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                target = living;
                lastHit = System.currentTimeMillis();
                if (config.sound) playSound();
            }
            return ActionResult.PASS;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(ZyqenVisuals::render);
    }

    public static void playSound() {
        int type = Math.floorMod(config.soundType, SOUNDS.length);
        SoundEvent event;
        if (type < CUSTOM.length) {
            event = SoundEvent.of(Identifier.of("zyqenvisuals", CUSTOM[type]));
        } else {
            event = switch (type - CUSTOM.length) {
                case 0 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
                case 1 -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
                case 2 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
                default -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
            };
        }
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(event, config.pitch, config.volume));
    }

    public static int color() {
        float hue = config.rainbow ? (System.currentTimeMillis() % 4000L) / 4000.0f : config.hue;
        return MathHelper.hsvToRgb(hue % 1.0f, config.saturation, config.brightness);
    }

    private static void render(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        if (!config.aura || target == null || !target.isAlive() || target.isInvisible()
                || target.getEntityWorld() != mc.world || now - lastHit > (long) (config.duration * 1000)) return;

        CameraRenderState camera = ctx.worldState().cameraRenderState;
        Vec3d pos = target.getLerpedPos(mc.getRenderTickCounter().getTickProgress(false)).subtract(camera.pos);
        MatrixStack matrices = ctx.matrices();
        VertexConsumer buffer = ctx.consumers().getBuffer(RenderLayers.lightning());
        int rgb = color();
        double time = (now % 100000L) / 1000.0;
        float radius = target.getWidth() * 0.9f + 0.1f * config.size;
        int count = Math.round(24 * config.length);

        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < count; i++) {
                double angle = time * 4.0 + strand * Math.PI * 2.0 / 3.0 - i * 0.09;
                double wave = Math.sin(time * 2.0 + strand * 2 - i * 0.06);
                float fade = 1.0f - (float) i / count;
                matrices.push();
                matrices.translate(pos.x + Math.cos(angle) * radius,
                        pos.y + target.getHeight() * (0.5 + 0.4 * wave),
                        pos.z + Math.sin(angle) * radius);
                matrices.multiply(camera.orientation);
                Matrix4f m = matrices.peek().getPositionMatrix();
                quad(buffer, m, 0.11f * fade * config.size, 0.0f, rgb, (int) (60 * fade));
                quad(buffer, m, 0.045f * fade * config.size, 0.001f, rgb, (int) (230 * fade));
                matrices.pop();
            }
        }
    }

    private static void quad(VertexConsumer b, Matrix4f m, float s, float z, int rgb, int a) {
        int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, bl = rgb & 0xFF;
        b.vertex(m, -s, 0, z).color(r, g, bl, a);
        b.vertex(m, 0, -s, z).color(r, g, bl, a);
        b.vertex(m, s, 0, z).color(r, g, bl, a);
        b.vertex(m, 0, s, z).color(r, g, bl, a);
    }
}
