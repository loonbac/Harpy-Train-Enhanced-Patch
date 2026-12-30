package enhanced.harpy.mixin;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import dev.doctor4t.wathe.game.gamemode.MurderGameMode;
import enhanced.harpy.medico.MedicoAssignment;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MurderGameMode.class)
public abstract class MurderGameModeMedicoMixin {
    @Inject(method = "assignRolesAndGetKillerCount", remap = false,
            at = @At(value = "INVOKE",
                    target = "Ldev/doctor4t/wathe/cca/ScoreboardRoleSelectorComponent;assignVigilantes(Lnet/minecraft/server/world/ServerWorld;Ldev/doctor4t/wathe/cca/GameWorldComponent;Ljava/util/List;I)V",
                    shift = At.Shift.AFTER))
    private static void harpyEnhanced$assignMedicos(ServerWorld world, List<ServerPlayerEntity> players,
                                                    GameWorldComponent gameComponent, CallbackInfoReturnable<Integer> cir) {
        MedicoAssignment.assign(world, gameComponent, players);
    }
}
