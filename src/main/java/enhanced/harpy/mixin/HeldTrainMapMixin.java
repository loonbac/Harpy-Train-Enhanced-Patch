package enhanced.harpy.mixin;

import enhanced.harpy.client.render.HeldTrainMap;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the vanilla first-person item render with the held tablet
 * while the Localizador raises it, mirroring Harpy's CallPhoneHeldItemMixin
 * for the video-call phone.
 */
@Mixin(HeldItemRenderer.class)
public abstract class HeldTrainMapMixin {
    @Shadow(remap = false)
    private void method_3219(MatrixStack matrices, VertexConsumerProvider consumers,
                              int light, float equipProgress, float swingProgress, Arm arm) {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private void method_3216(MatrixStack matrices, VertexConsumerProvider consumers, int light, Arm arm) {
        throw new AssertionError();
    }

    // Remap is disabled because the committed resources refmap is an empty
    // stub: the intermediary names are targeted directly.
    @Inject(method = "method_3228", at = @At("HEAD"), cancellable = true, remap = false)
    private void harpyEnhanced$renderHeldTablet(AbstractClientPlayerEntity player, float tickDelta,
                                                float pitch, Hand hand, float swingProgress,
                                                ItemStack item, float equipProgress,
                                                MatrixStack matrices, VertexConsumerProvider consumers,
                                                int light, CallbackInfo ci) {
        if (!HeldTrainMap.active(player, hand, item)) {
            return;
        }
        ci.cancel();
        HeldTrainMap.render(matrices, consumers, light, equipProgress, swingProgress, tickDelta,
                (m, c, l, e, s, arm) -> this.method_3216(m, c, l, arm));
    }
}
