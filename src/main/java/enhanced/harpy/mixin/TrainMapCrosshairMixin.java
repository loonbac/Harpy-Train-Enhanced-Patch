package enhanced.harpy.mixin;

import enhanced.harpy.client.render.HeldTrainMap;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the crosshair while the Localizador's tablet is raised in
 * consult pose, so the held map never fights the HUD reticle.
 */
@Mixin(InGameHud.class)
public abstract class TrainMapCrosshairMixin {
    // Remap is disabled because the committed resources refmap is an empty
    // stub: the intermediary name is targeted directly.
    @Inject(method = "method_1736(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void harpyEnhanced$hideCrosshairInConsult(DrawContext context,
                                                      RenderTickCounter tickCounter,
                                                      CallbackInfo ci) {
        if (HeldTrainMap.isConsulting()) {
            ci.cancel();
        }
    }
}
