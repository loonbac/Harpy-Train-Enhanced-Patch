package enhanced.harpy.alertador;

import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import dev.doctor4t.wathe.index.HarpyItems;
import enhanced.harpy.medico.EnhancedGameWorld;
import enhanced.harpy.medico.EnhancedRoleSelector;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * Assigns the configured number of Alertadores among the players who are
 * still plain passengers (after killers and vigilantes were picked) and hands
 * each Alertador a phone. Players reserved with forceRole alertador are
 * assigned first, even when the configured count is 0.
 */
public final class AlertadorAssignment {
    private AlertadorAssignment() {
    }

    public static void assign(ServerWorld world, GameWorldComponent game, List<ServerPlayerEntity> players) {
        int count = ((EnhancedGameWorld) game).getAlertadorCount();
        ScoreboardRoleSelectorComponent selector = ScoreboardRoleSelectorComponent.KEY.get(world.getScoreboard());
        List<UUID> forced = new ArrayList<>(((EnhancedRoleSelector) selector).getForcedAlertadores());
        ((EnhancedRoleSelector) selector).getForcedAlertadores().clear();
        int forcedAssigned = 0;
        for (ServerPlayerEntity player : players) {
            if (!forced.contains(player.getUuid())) {
                continue;
            }
            if (!game.isRole(player, WatheRoles.CIVILIAN)) {
                continue;
            }
            game.addRole(player, AlertadorRole.ALERTADOR);
            player.getInventory().insertStack(new ItemStack(HarpyItems.PHONE));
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
            ServerPlayerEntity alertador = candidates.get(i);
            game.addRole(alertador, AlertadorRole.ALERTADOR);
            alertador.getInventory().insertStack(new ItemStack(HarpyItems.PHONE));
        }
    }
}
