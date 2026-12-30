package enhanced.harpy.mixin;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.HarpyGameFunctions;
import dev.doctor4t.wathe.game.phone.PhoneService;
import dev.doctor4t.wathe.network.PhoneInboxPayload;
import enhanced.harpy.alertador.AlertadorRole;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * When an Alertador dies, sends a phone message to every other player who is
 * holding a phone at that moment, using Harpy's own phone delivery path.
 */
@Mixin(HarpyGameFunctions.class)
public abstract class HarpyGameFunctionsAlertadorMixin {
    @Inject(method = "killPlayer", remap = false,
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                    target = "Ldev/doctor4t/wathe/game/MatchResults;recordDeath(Lnet/minecraft/class_1657;Lnet/minecraft/class_1657;Lnet/minecraft/class_2960;)V"))
    private static void harpyEnhanced$alertOnAlertadorDeath(PlayerEntity victim, boolean flag,
                                                            PlayerEntity killer, Identifier cause,
                                                            CallbackInfo ci) {
        if (!(victim instanceof ServerPlayerEntity sp)) {
            return;
        }
        GameWorldComponent game = GameWorldComponent.KEY.get(sp.getServerWorld());
        if (!game.isRole(sp, AlertadorRole.ALERTADOR)) {
            return;
        }
        String content = Text.translatable("alertador.wathe.death_message",
                sp.getGameProfile().getName()).getString();
        for (ServerPlayerEntity target : sp.getServerWorld().getPlayers()) {
            if (target == sp || !PhoneService.hasPhone(target)) {
                continue;
            }
            PhoneServiceAlertadorMixin.harpyEnhanced$deliver(sp, target,
                    PhoneServiceAlertadorMixin.harpyEnhanced$nextMessageId(),
                    PhoneInboxPayload.MESSAGE, content, false);
        }
    }
}
