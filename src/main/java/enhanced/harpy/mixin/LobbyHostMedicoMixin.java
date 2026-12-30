package enhanced.harpy.mixin;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.lobby.LobbyHost;
import dev.doctor4t.wathe.network.LobbyHostPayload;
import enhanced.harpy.medico.EnhancedGameWorld;
import enhanced.harpy.medico.MedicoPayloadCount;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stores the host's Medico count on the game component right after Harpy
 * stores the vigilante count, before a payload with start=true launches.
 */
@Mixin(LobbyHost.class)
public abstract class LobbyHostMedicoMixin {
    @Inject(method = "handle", remap = false,
            at = @At(value = "INVOKE",
                    target = "Ldev/doctor4t/wathe/cca/HarpyGameWorld;setVigilanteCount(I)V",
                    shift = At.Shift.AFTER))
    private static void harpyEnhanced$applyMedicoCount(ServerPlayerEntity player, LobbyHostPayload payload, CallbackInfo ci) {
        GameWorldComponent game = GameWorldComponent.KEY.get(player.getServerWorld());
        int count = ((MedicoPayloadCount) (Object) payload).getMedicoCount();
        ((EnhancedGameWorld) game).setMedicoCount(Math.max(0, Math.min(7, count)));
        int alertadorCount = ((MedicoPayloadCount) (Object) payload).getAlertadorCount();
        ((EnhancedGameWorld) game).setAlertadorCount(Math.max(0, Math.min(7, alertadorCount)));
        int ingenieroCount = ((MedicoPayloadCount) (Object) payload).getIngenieroCount();
        ((EnhancedGameWorld) game).setIngenieroCount(Math.max(0, Math.min(7, ingenieroCount)));
        int localizadorCount = ((MedicoPayloadCount) (Object) payload).getLocalizadorCount();
        ((EnhancedGameWorld) game).setLocalizadorCount(Math.max(0, Math.min(7, localizadorCount)));
    }
}
