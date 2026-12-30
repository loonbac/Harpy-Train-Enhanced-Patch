package enhanced.harpy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.HarpyScoreboardRoleSelector;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.command.HarpyForceRoleCommand;
import enhanced.harpy.localizador.LocalizadorRole;
import enhanced.harpy.localizador.TrainMapItem;
import enhanced.harpy.medico.EnhancedRoleSelector;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Teaches Harpy's forceRole command about the Localizador role: queueing another
 * role drops any stale Localizador reservation, the not_running gate lets
 * Localizador through (reserving players like killer/vigilante do), and the role
 * announcement resolves Localizador to its own text. No applyNow item: the role
 * has no starting item.
 */
@Mixin(HarpyForceRoleCommand.class)
public abstract class HarpyForceRoleCommandLocalizadorMixin {
    @Inject(method = "queue", at = @At("TAIL"), remap = false)
    private static void harpyEnhanced$queueLocalizador(ScoreboardRoleSelectorComponent selector, UUID uuid, Role role, CallbackInfo ci) {
        ((EnhancedRoleSelector) selector).getForcedLocalizadores().remove(uuid);
        if (role == LocalizadorRole.LOCALIZADOR) {
            ((EnhancedRoleSelector) selector).getForcedLocalizadores().add(uuid);
        }
    }

    @Inject(method = "execute", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/class_2168;method_9213(Lnet/minecraft/class_2561;)V",
            ordinal = 1), cancellable = true, remap = false)
    private static void harpyEnhanced$forceLocalizador(ServerCommandSource source, String id,
                                                     Collection<ServerPlayerEntity> players,
                                                     CallbackInfoReturnable<Integer> cir,
                                                     @Local(index = 3) Role role,
                                                     @Local(index = 6) ScoreboardRoleSelectorComponent selector) {
        if (role != LocalizadorRole.LOCALIZADOR) {
            return;
        }
        for (ServerPlayerEntity player : players) {
            UUID uuid = player.getUuid();
            selector.forcedKillers.remove(uuid);
            selector.forcedVigilantes.remove(uuid);
            ((HarpyScoreboardRoleSelector) selector).getForcedShapeshifters().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedMedicos().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedAlertadores().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedIngenieros().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedLocalizadores().add(uuid);
        }
        source.sendFeedback(() -> Text.translatable("wathe.force_role.queued",
                harpyEnhanced$localizadorNames(players), harpyEnhanced$localizadorRoleName(role)), true);
        cir.setReturnValue(players.size());
    }

    @Inject(method = "applyNow", at = @At("TAIL"), remap = false)
    private static void harpyEnhanced$giveLocalizadorMap(GameWorldComponent game, ServerPlayerEntity player, Role role, CallbackInfo ci) {
        if (role != LocalizadorRole.LOCALIZADOR) {
            return;
        }
        enhanced.harpy.localizador.TrainMapTextureService.sendTo(player);
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(TrainMapItem.ITEM)) {
                return;
            }
        }
        player.getInventory().insertStack(new ItemStack(TrainMapItem.ITEM));
    }

    @ModifyReturnValue(method = "announcement", at = @At("RETURN"), remap = false)
    private static RoleAnnouncementTexts.RoleAnnouncementText harpyEnhanced$localizadorAnnouncement(
            RoleAnnouncementTexts.RoleAnnouncementText original, Role role) {
        if (role == LocalizadorRole.LOCALIZADOR) {
            return LocalizadorRole.TEXT;
        }
        return original;
    }

    private static Text harpyEnhanced$localizadorRoleName(Role role) {
        return Text.translatable("hud.wathe.role." + role.identifier().getPath());
    }

    private static Text harpyEnhanced$localizadorNames(Collection<ServerPlayerEntity> players) {
        return Text.literal(String.join(", ",
                players.stream().map(player -> player.getGameProfile().getName()).toList()));
    }
}
