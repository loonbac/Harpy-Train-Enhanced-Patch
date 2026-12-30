package enhanced.harpy.mixin;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.gamemode.HarpyMurderGameMode;
import enhanced.harpy.localizador.LocalizadorAssignment;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HarpyMurderGameMode.class)
public abstract class HarpyMurderGameModeLocalizadorMixin {
    @Inject(method = "assignRolesAndGetKillerCount", remap = false,
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                    target = "Ldev/doctor4t/wathe/game/gamemode/HarpyMurderGameMode;assignShapeshifters(Lnet/minecraft/class_3218;Ldev/doctor4t/wathe/cca/GameWorldComponent;Ljava/util/List;)V"))
    private static void harpyEnhanced$assignLocalizadors(ServerWorld world, List<ServerPlayerEntity> players,
                                                       GameWorldComponent gameComponent, CallbackInfoReturnable<Integer> cir) {
        LocalizadorAssignment.assign(world, gameComponent, players);
    }
}
