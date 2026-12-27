package pl.zyqen.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.zyqen.Config;
import pl.zyqen.Knife;
import pl.zyqen.ZyqenVisuals;

/** Zamiast miecza w pierwszej osobie pokazuje noz 3D z reka. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Shadow
    private void renderArmHoldingItem(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                                      float equipProgress, float swingProgress, Arm arm) {
    }

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void zyqen$knife(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                             float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                             OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        Config c = ZyqenVisuals.config;
        if (c == null || !c.knife || hand != Hand.MAIN_HAND || !item.isIn(ItemTags.SWORDS)) return;
        Arm arm = player.getMainArm();
        float side = arm == Arm.RIGHT ? 1f : -1f;
        matrices.push();
        Knife.begin(matrices, side, swingProgress);
        if (!player.isInvisible()) {
            matrices.push();
            renderArmHoldingItem(matrices, queue, light, equipProgress, swingProgress, arm);
            matrices.pop();
        }
        Knife.render(matrices, queue, light, side, swingProgress, equipProgress);
        matrices.pop();
        ci.cancel();
    }
}
