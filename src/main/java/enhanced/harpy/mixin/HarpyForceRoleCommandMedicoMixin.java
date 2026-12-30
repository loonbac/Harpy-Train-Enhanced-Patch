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
import enhanced.harpy.medico.EnhancedRoleSelector;
import enhanced.harpy.medico.MedicoRole;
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
 * Teaches Harpy's forceRole command about the Medico role: queueing another
 * role drops any stale Medico reservation, the not_running gate lets Medico
 * through (reserving players like killer/vigilante do), and the role
 * announcement resolves Medico to its own text.
 */
@Mixin(HarpyForceRoleCommand.class)
public abstract class HarpyForceRoleCommandMedicoMixin {
    @Inject(method = "queue", at = @At("TAIL"), remap = false)
    private static void harpyEnhanced$queueMedico(ScoreboardRoleSelectorComponent selector, UUID uuid, Role role, CallbackInfo ci) {
        ((EnhancedRoleSelector) selector).getForcedMedicos().remove(uuid);
        if (role == MedicoRole.MEDICO) {
            ((EnhancedRoleSelector) selector).getForcedMedicos().add(uuid);
        }
    }

    @Inject(method = "execute", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/class_2168;method_9213(Lnet/minecraft/class_2561;)V",
            ordinal = 1), cancellable = true, remap = false)
    private static void harpyEnhanced$forceMedico(ServerCommandSource source, String id,
                                                  Collection<ServerPlayerEntity> players,
                                                  CallbackInfoReturnable<Integer> cir,
                                                  @Local(index = 3) Role role,
                                                  @Local(index = 6) ScoreboardRoleSelectorComponent selector) {
        if (role != MedicoRole.MEDICO) {
            return;
        }
        for (ServerPlayerEntity player : players) {
            UUID uuid = player.getUuid();
            selector.forcedKillers.remove(uuid);
            selector.forcedVigilantes.remove(uuid);
            ((HarpyScoreboardRoleSelector) selector).getForcedShapeshifters().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedMedicos().add(uuid);
        }
        source.sendFeedback(() -> Text.translatable("wathe.force_role.queued",
                harpyEnhanced$names(players), harpyEnhanced$roleName(role)), true);
        cir.setReturnValue(players.size());
    }

    @ModifyReturnValue(method = "announcement", at = @At("RETURN"), remap = false)
    private static RoleAnnouncementTexts.RoleAnnouncementText harpyEnhanced$medicoAnnouncement(
            RoleAnnouncementTexts.RoleAnnouncementText original, Role role) {
        if (role == MedicoRole.MEDICO) {
            return MedicoRole.TEXT;
        }
        return original;
    }

    @Inject(method = "applyNow", at = @At("TAIL"), remap = false)
    private static void harpyEnhanced$giveMedicoTablet(GameWorldComponent game, ServerPlayerEntity player, Role role, CallbackInfo ci) {
        if (role != MedicoRole.MEDICO) {
            return;
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(HarpyItems.VITALS_TABLET)) {
                return;
            }
        }
        player.getInventory().insertStack(new ItemStack(HarpyItems.VITALS_TABLET));
    }

    private static Text harpyEnhanced$roleName(Role role) {
        return Text.translatable("hud.wathe.role." + role.identifier().getPath());
    }

    private static Text harpyEnhanced$names(Collection<ServerPlayerEntity> players) {
        return Text.literal(String.join(", ",
                players.stream().map(player -> player.getGameProfile().getName()).toList()));
    }
}
