package enhanced.harpy.mixin;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.game.gamemode.HarpyMurderGameMode;
import enhanced.harpy.alertador.AlertadorRole;
import enhanced.harpy.ingeniero.IngenieroRole;
import enhanced.harpy.localizador.LocalizadorRole;
import enhanced.harpy.medico.MedicoRole;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HarpyMurderGameMode.class)
public abstract class HarpyAnnouncementMedicoMixin {
    @Inject(method = "getAnnouncement", at = @At("HEAD"), cancellable = true, remap = false)
    private static void harpyEnhanced$medicoAnnouncement(GameWorldComponent gameComponent, ServerPlayerEntity player,
                                                         CallbackInfoReturnable<RoleAnnouncementTexts.RoleAnnouncementText> cir) {
        if (gameComponent.isRole(player, MedicoRole.MEDICO)) {
            cir.setReturnValue(MedicoRole.TEXT);
            return;
        }
        if (gameComponent.isRole(player, AlertadorRole.ALERTADOR)) {
            cir.setReturnValue(AlertadorRole.TEXT);
            return;
        }
        if (gameComponent.isRole(player, IngenieroRole.INGENIERO)) {
            cir.setReturnValue(IngenieroRole.TEXT);
        }
        if (gameComponent.isRole(player, LocalizadorRole.LOCALIZADOR)) {
            cir.setReturnValue(LocalizadorRole.TEXT);
        }
    }
}
