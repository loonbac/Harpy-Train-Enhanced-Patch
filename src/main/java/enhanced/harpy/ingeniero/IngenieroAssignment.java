package enhanced.harpy.ingeniero;

import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import enhanced.harpy.medico.EnhancedGameWorld;
import enhanced.harpy.medico.EnhancedRoleSelector;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * Assigns the configured number of Ingenieros among the players who are
 * still plain passengers (after killers and vigilantes were picked). Players
 * reserved with forceRole ingeniero are assigned first, even when the
 * configured count is 0. No starting item is granted: the role's effect is
 * vent access (see VentServiceIngenieroMixin).
 */
public final class IngenieroAssignment {
    private IngenieroAssignment() {
    }

    public static void assign(ServerWorld world, GameWorldComponent game, List<ServerPlayerEntity> players) {
        int count = ((EnhancedGameWorld) game).getIngenieroCount();
        ScoreboardRoleSelectorComponent selector = ScoreboardRoleSelectorComponent.KEY.get(world.getScoreboard());
        List<UUID> forced = new ArrayList<>(((EnhancedRoleSelector) selector).getForcedIngenieros());
        ((EnhancedRoleSelector) selector).getForcedIngenieros().clear();
        int forcedAssigned = 0;
        for (ServerPlayerEntity player : players) {
            if (!forced.contains(player.getUuid())) {
                continue;
            }
            if (!game.isRole(player, WatheRoles.CIVILIAN)) {
                continue;
            }
            game.addRole(player, IngenieroRole.INGENIERO);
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
            ServerPlayerEntity ingeniero = candidates.get(i);
            game.addRole(ingeniero, IngenieroRole.INGENIERO);
        }
    }
}
