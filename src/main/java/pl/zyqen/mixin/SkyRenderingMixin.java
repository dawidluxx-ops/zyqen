package pl.zyqen.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.zyqen.Config;
import pl.zyqen.ZyqenVisuals;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void zyqen$sky(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
        Config c = ZyqenVisuals.config;
        if (c != null && c.sky) {
            state.shouldRenderSkyDark = false; // bez czarnego dysku pod horyzontem
            state.skyColor = 0xFF000000 | MathHelper.hsvToRgb(c.skyHue % 1.0f, c.skySat, c.skyVal);
        }
    }
}
