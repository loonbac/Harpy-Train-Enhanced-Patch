package enhanced.harpy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.HarpyScoreboardRoleSelector;
import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.command.HarpyForceRoleCommand;
import dev.doctor4t.wathe.index.HarpyItems;
import enhanced.harpy.alertador.AlertadorRole;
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
 * Teaches Harpy's forceRole command about the Alertador role: queueing another
 * role drops any stale Alertador reservation, the not_running gate lets
 * Alertador through (reserving players like killer/vigilante do), the role
 * announcement resolves Alertador to its own text, and applyNow hands the
 * player a phone once.
 */
@Mixin(HarpyForceRoleCommand.class)
public abstract class HarpyForceRoleCommandAlertadorMixin {
    @Inject(method = "queue", at = @At("TAIL"), remap = false)
    private static void harpyEnhanced$queueAlertador(ScoreboardRoleSelectorComponent selector, UUID uuid, Role role, CallbackInfo ci) {
        ((EnhancedRoleSelector) selector).getForcedAlertadores().remove(uuid);
        if (role == AlertadorRole.ALERTADOR) {
            ((EnhancedRoleSelector) selector).getForcedAlertadores().add(uuid);
        }
    }

    @Inject(method = "execute", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/class_2168;method_9213(Lnet/minecraft/class_2561;)V",
            ordinal = 1), cancellable = true, remap = false)
    private static void harpyEnhanced$forceAlertador(ServerCommandSource source, String id,
                                                     Collection<ServerPlayerEntity> players,
                                                     CallbackInfoReturnable<Integer> cir,
                                                     @Local(index = 3) Role role,
                                                     @Local(index = 6) ScoreboardRoleSelectorComponent selector) {
        if (role != AlertadorRole.ALERTADOR) {
            return;
        }
        for (ServerPlayerEntity player : players) {
            UUID uuid = player.getUuid();
            selector.forcedKillers.remove(uuid);
            selector.forcedVigilantes.remove(uuid);
            ((HarpyScoreboardRoleSelector) selector).getForcedShapeshifters().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedMedicos().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedAlertadores().add(uuid);
        }
        source.sendFeedback(() -> Text.translatable("wathe.force_role.queued",
                harpyEnhanced$alertadorNames(players), harpyEnhanced$alertadorRoleName(role)), true);
        cir.setReturnValue(players.size());
    }

    @ModifyReturnValue(method = "announcement", at = @At("RETURN"), remap = false)
    private static RoleAnnouncementTexts.RoleAnnouncementText harpyEnhanced$alertadorAnnouncement(
            RoleAnnouncementTexts.RoleAnnouncementText original, Role role) {
        if (role == AlertadorRole.ALERTADOR) {
            return AlertadorRole.TEXT;
        }
        return original;
    }

    @Inject(method = "applyNow", at = @At("TAIL"), remap = false)
    private static void harpyEnhanced$giveAlertadorPhone(GameWorldComponent game, ServerPlayerEntity player, Role role, CallbackInfo ci) {
        if (role != AlertadorRole.ALERTADOR) {
            return;
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(HarpyItems.PHONE)) {
                return;
            }
        }
        player.getInventory().insertStack(new ItemStack(HarpyItems.PHONE));
    }

    private static Text harpyEnhanced$alertadorRoleName(Role role) {
        return Text.translatable("hud.wathe.role." + role.identifier().getPath());
    }

    private static Text harpyEnhanced$alertadorNames(Collection<ServerPlayerEntity> players) {
        return Text.literal(String.join(", ",
                players.stream().map(player -> player.getGameProfile().getName()).toList()));
    }
}
