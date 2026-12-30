package enhanced.harpy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.HarpyScoreboardRoleSelector;
import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.command.HarpyForceRoleCommand;
import enhanced.harpy.ingeniero.IngenieroRole;
import enhanced.harpy.medico.EnhancedRoleSelector;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Teaches Harpy's forceRole command about the Ingeniero role: queueing another
 * role drops any stale Ingeniero reservation, the not_running gate lets
 * Ingeniero through (reserving players like killer/vigilante do), and the role
 * announcement resolves Ingeniero to its own text. No applyNow item: the role
 * has no starting item.
 */
@Mixin(HarpyForceRoleCommand.class)
public abstract class HarpyForceRoleCommandIngenieroMixin {
    @Inject(method = "queue", at = @At("TAIL"), remap = false)
    private static void harpyEnhanced$queueIngeniero(ScoreboardRoleSelectorComponent selector, UUID uuid, Role role, CallbackInfo ci) {
        ((EnhancedRoleSelector) selector).getForcedIngenieros().remove(uuid);
        if (role == IngenieroRole.INGENIERO) {
            ((EnhancedRoleSelector) selector).getForcedIngenieros().add(uuid);
        }
    }

    @Inject(method = "execute", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/class_2168;method_9213(Lnet/minecraft/class_2561;)V",
            ordinal = 1), cancellable = true, remap = false)
    private static void harpyEnhanced$forceIngeniero(ServerCommandSource source, String id,
                                                     Collection<ServerPlayerEntity> players,
                                                     CallbackInfoReturnable<Integer> cir,
                                                     @Local(index = 3) Role role,
                                                     @Local(index = 6) ScoreboardRoleSelectorComponent selector) {
        if (role != IngenieroRole.INGENIERO) {
            return;
        }
        for (ServerPlayerEntity player : players) {
            UUID uuid = player.getUuid();
            selector.forcedKillers.remove(uuid);
            selector.forcedVigilantes.remove(uuid);
            ((HarpyScoreboardRoleSelector) selector).getForcedShapeshifters().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedMedicos().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedAlertadores().remove(uuid);
            ((EnhancedRoleSelector) selector).getForcedIngenieros().add(uuid);
        }
        source.sendFeedback(() -> Text.translatable("wathe.force_role.queued",
                harpyEnhanced$ingenieroNames(players), harpyEnhanced$ingenieroRoleName(role)), true);
        cir.setReturnValue(players.size());
    }

    @ModifyReturnValue(method = "announcement", at = @At("RETURN"), remap = false)
    private static RoleAnnouncementTexts.RoleAnnouncementText harpyEnhanced$ingenieroAnnouncement(
            RoleAnnouncementTexts.RoleAnnouncementText original, Role role) {
        if (role == IngenieroRole.INGENIERO) {
            return IngenieroRole.TEXT;
        }
        return original;
    }

    private static Text harpyEnhanced$ingenieroRoleName(Role role) {
        return Text.translatable("hud.wathe.role." + role.identifier().getPath());
    }

    private static Text harpyEnhanced$ingenieroNames(Collection<ServerPlayerEntity> players) {
        return Text.literal(String.join(", ",
                players.stream().map(player -> player.getGameProfile().getName()).toList()));
    }
}
