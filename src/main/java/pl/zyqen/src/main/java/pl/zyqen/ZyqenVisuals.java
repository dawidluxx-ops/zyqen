package pl.zyqen;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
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
import java.util.ArrayDeque;

public class ZyqenVisuals implements ClientModInitializer {
    public static final String[] SOUNDS = {"Creamy keys", "Pop", "Bąbelek", "Drewno", "Klik", "XP", "Ametyst", "Strzała", "Dzwonek"};
    private static final String[] CUSTOM = {"creamy", "pop", "bubble", "wood", "click"};
    public static final String[] TRAIL_STYLES = {"Wstęga", "Dwie linie", "Cząsteczki", "Fala"};
    public static final String[] AURA_STYLES = {"Zwykła", "Przecinająca"};
    public static Config config;
    private static LivingEntity target;
    private static long lastHit;
    private static final ArrayDeque<Point> TRAIL = new ArrayDeque<>();
    private static Object trailWorld;

    private record Point(Vec3d pos, long time) {}

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("zyqenvisuals", "main"));
        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding("Zyqen Visuals - menu", 344,
                category));
        KeyBinding inspect = KeyBindingHelper.registerKeyBinding(new KeyBinding("Zyqen Visuals - obejrzyj nóż", 82,
                category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (inspect.wasPressed()) Knife.inspect();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) client.setScreen(new MenuScreen());
        });
        HudElementRegistry.addLast(Identifier.of("zyqenvisuals", "topbar"), (ctx, tick) -> TopBar.render(ctx));
        if (config.lyrics) Lyrics.start();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Lyrics.stop());
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                target = living;
                lastHit = System.currentTimeMillis();
                if (config.sound) playSound();
            }
            return ActionResult.PASS;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(SkyDome::render);
        WorldRenderEvents.AFTER_ENTITIES.register(ZyqenVisuals::render);
        WorldRenderEvents.AFTER_ENTITIES.register(ZyqenVisuals::renderTrail);
        WorldRenderEvents.AFTER_ENTITIES.register(WorldLyrics::render);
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
        boolean hit = config.aura && target != null && target.isAlive() && !target.isInvisible()
                && target.getEntityWorld() == mc.world
                && System.currentTimeMillis() - lastHit <= (long) (config.duration * 1000);
        if (hit) aura(ctx, target);
        if (config.self && mc.player != null && !mc.options.getPerspective().isFirstPerson() && !mc.player.isInvisible() && !(hit && target == mc.player)) {
            aura(ctx, mc.player);
        }
    }

    private static void aura(WorldRenderContext ctx, LivingEntity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();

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
                // przecinajaca: kazda linia leci po pochylonym okregu, wiec sie krzyzuja
                double wave = config.auraStyle == 1
                        ? Math.sin(angle - strand * Math.PI * 2.0 / 3.0)
                        : Math.sin(time * 2.0 + strand * 2 - i * 0.06);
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

    private static void renderTrail(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!config.trail || mc.player == null || mc.player.isInvisible() || mc.world != trailWorld) {
            TRAIL.clear();
            trailWorld = mc.world;
            return;
        }
        long now = System.currentTimeMillis();
        long life = (long) (config.trailTime * 1000);
        Vec3d current = mc.player.getLerpedPos(mc.getRenderTickCounter().getTickProgress(false));
        if (TRAIL.isEmpty() || TRAIL.peekLast().pos().squaredDistanceTo(current) > 0.01) {
            // po teleporcie nie rysujemy kreski przez pol mapy
            if (!TRAIL.isEmpty() && TRAIL.peekLast().pos().squaredDistanceTo(current) > 64) TRAIL.clear();
            TRAIL.addLast(new Point(current, now));
        }
        while (!TRAIL.isEmpty() && now - TRAIL.peekFirst().time() > life) TRAIL.removeFirst();

        if (mc.options.getPerspective().isFirstPerson()) return;

        Vec3d camera = ctx.worldState().cameraRenderState.pos;
        Matrix4f m = ctx.matrices().peek().getPositionMatrix();
        VertexConsumer b = ctx.consumers().getBuffer(RenderLayers.lightning());
        int rgb = MathHelper.hsvToRgb(config.trailHue % 1.0f, config.trailSat, config.trailVal);

        int style = Math.floorMod(config.trailStyle, TRAIL_STYLES.length);
        float h = config.trailHeight;
        Point previous = null;
        for (Point p : TRAIL) {
            if (previous != null) {
                Vec3d p1 = previous.pos().subtract(camera), p2 = p.pos().subtract(camera);
                int a1 = (int) (170 * Math.max(0f, 1f - (float) (now - previous.time()) / life));
                int a2 = (int) (170 * Math.max(0f, 1f - (float) (now - p.time()) / life));
                float x1 = (float) p1.x, y1 = (float) p1.y + 0.1f, z1 = (float) p1.z;
                float x2 = (float) p2.x, y2 = (float) p2.y + 0.1f, z2 = (float) p2.z;

                if (style == 0) { // wstega
                    band(b, m, x1, y1, z1, x2, y2, z2, h, rgb, a1, a2);
                } else if (style == 1) { // dwie linie
                    band(b, m, x1, y1, z1, x2, y2, z2, 0.07f, rgb, a1, a2);
                    band(b, m, x1, y1 + h, z1, x2, y2 + h, z2, 0.07f, rgb, a1, a2);
                } else if (style == 2) { // czasteczki
                    float off = (float) ((previous.time() % 7) / 7.0) * h;
                    float size = 0.04f + 0.05f * a1 / 170f;
                    band(b, m, x1 - size, y1 + off, z1, x1 + size, y1 + off, z1, size * 2, rgb, a1, a1);
                    band(b, m, x1, y1 + off, z1 - size, x1, y1 + off, z1 + size, size * 2, rgb, a1, a1);
                } else { // fala
                    float w1 = (float) (Math.sin(previous.time() / 110.0) * 0.5 + 0.5) * h;
                    float w2 = (float) (Math.sin(p.time() / 110.0) * 0.5 + 0.5) * h;
                    band(b, m, x1, y1 + w1, z1, x2, y2 + w2, z2, 0.12f, rgb, a1, a2);
                }
            }
            previous = p;
        }
    }

    /** Pionowy pasek miedzy dwoma punktami, widoczny z obu stron. */
    private static void band(VertexConsumer b, Matrix4f m, float x1, float y1, float z1,
                             float x2, float y2, float z2, float h, int rgb, int a1, int a2) {
        int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, bl = rgb & 0xFF;
        b.vertex(m, x1, y1, z1).color(r, g, bl, a1);
        b.vertex(m, x2, y2, z2).color(r, g, bl, a2);
        b.vertex(m, x2, y2 + h, z2).color(r, g, bl, a2);
        b.vertex(m, x1, y1 + h, z1).color(r, g, bl, a1);
        b.vertex(m, x1, y1 + h, z1).color(r, g, bl, a1);
        b.vertex(m, x2, y2 + h, z2).color(r, g, bl, a2);
        b.vertex(m, x2, y2, z2).color(r, g, bl, a2);
        b.vertex(m, x1, y1, z1).color(r, g, bl, a1);
    }

    private static void quad(VertexConsumer b, Matrix4f m, float s, float z, int rgb, int a) {
        int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, bl = rgb & 0xFF;
        b.vertex(m, -s, 0, z).color(r, g, bl, a);
        b.vertex(m, 0, -s, z).color(r, g, bl, a);
        b.vertex(m, s, 0, z).color(r, g, bl, a);
        b.vertex(m, 0, s, z).color(r, g, bl, a);
    }
}
