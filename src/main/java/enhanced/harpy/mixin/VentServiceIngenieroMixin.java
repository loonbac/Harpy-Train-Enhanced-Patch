package enhanced.harpy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.HarpyGameWorld;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.game.vent.VentService;
import enhanced.harpy.ingeniero.IngenieroRole;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Broadens VentService.canUse for the Ingeniero role only. Replicates the
 * non-role conditions of canUse (alive survival player, running game, vents
 * enabled) so disabled vents and dead players stay excluded, then accepts the
 * Ingeniero role in addition to whoever already could use vents.
 */
@Mixin(VentService.class)
public abstract class VentServiceIngenieroMixin {
    @ModifyReturnValue(method = "canUse", at = @At("RETURN"), remap = false)
    private static boolean harpyEnhanced$ingenieroCanUse(boolean original, PlayerEntity player) {
        if (original || player == null) {
            return original;
        }
        if (!player.isAlive() || !GameFunctions.isPlayerAliveAndSurvival(player)) {
            return false;
        }
        GameWorldComponent game = GameWorldComponent.KEY.get(player.getWorld());
        if (game == null || !game.isRunning() || !((HarpyGameWorld) game).areVentsEnabled()) {
            return false;
        }
        return game.isRole(player, IngenieroRole.INGENIERO);
    }
}
