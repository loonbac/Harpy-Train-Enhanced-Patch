package enhanced.harpy.medico;

import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import dev.doctor4t.wathe.index.HarpyItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * Assigns the configured number of Medicos among the players who are still
 * plain passengers (after killers and vigilantes were picked) and hands each
 * Medico the vitals tablet. Players reserved with forceRole medico are
 * assigned first, even when the configured count is 0. Nobody else can ever
 * hold a tablet: it is not sold while a Medico exists (see
 * HarpyPlayerShopMedicoMixin).
 */
public final class MedicoAssignment {
    private MedicoAssignment() {
    }

    public static void assign(ServerWorld world, GameWorldComponent game, List<ServerPlayerEntity> players) {
        int count = ((EnhancedGameWorld) game).getMedicoCount();
        ScoreboardRoleSelectorComponent selector = ScoreboardRoleSelectorComponent.KEY.get(world.getScoreboard());
        List<UUID> forced = new ArrayList<>(((EnhancedRoleSelector) selector).getForcedMedicos());
        ((EnhancedRoleSelector) selector).getForcedMedicos().clear();
        int forcedAssigned = 0;
        for (ServerPlayerEntity player : players) {
            if (!forced.contains(player.getUuid())) {
                continue;
            }
            if (!game.isRole(player, WatheRoles.CIVILIAN)) {
                continue;
            }
            game.addRole(player, MedicoRole.MEDICO);
            player.getInventory().insertStack(new ItemStack(HarpyItems.VITALS_TABLET));
            forcedAssigned++;
        }
        int remaining = Math.max(0, count - forcedAssigned);
        if (remaining <= 0) {
            return;
        }
        List<ServerPlayerEntity> candidates = new ArrayList<>();
        for (ServerPlayerEntity player : players) {
            if (game.isRole(player, WatheRoles.CIVILIAN)) {
                candidates.add(player);
            }
        }
        Collections.shuffle(candidates, new Random(world.getRandom().nextLong()));
        int amount = Math.min(remaining, candidates.size());
        for (int i = 0; i < amount; i++) {
            ServerPlayerEntity medico = candidates.get(i);
            game.addRole(medico, MedicoRole.MEDICO);
            medico.getInventory().insertStack(new ItemStack(HarpyItems.VITALS_TABLET));
        }
    }
}
