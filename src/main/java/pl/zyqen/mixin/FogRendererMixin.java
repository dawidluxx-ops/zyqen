package pl.zyqen.mixin;

import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.zyqen.Config;
import pl.zyqen.ZyqenVisuals;

/** Mgla w kolorze nieba, zeby za wyrenderowanymi chunkami nie bylo czerni. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
    private void zyqen$fog(Camera camera, float tickProgress, ClientWorld world, int viewDistance,
                           float skyDarkness, CallbackInfoReturnable<Vector4f> cir) {
        Config c = ZyqenVisuals.config;
        // w wodzie, lawie i sniegu zostaje normalna mgla
        if (c == null || !c.sky || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        int rgb = MathHelper.hsvToRgb(c.skyHue % 1.0f, c.skySat, c.skyVal);
        cir.setReturnValue(new Vector4f((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f,
                (rgb & 0xFF) / 255f, cir.getReturnValue().w));
    }
}
