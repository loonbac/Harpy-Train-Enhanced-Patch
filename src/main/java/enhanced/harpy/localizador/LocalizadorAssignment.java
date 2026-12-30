package enhanced.harpy.localizador;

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
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * Assigns the configured number of Localizadors among the players who are
 * still plain passengers (after killers and vigilantes were picked). Players
 * reserved with forceRole localizador are assigned first, even when the
 * configured count is 0. No starting item is granted: the role's effect is
 * vent access (see VentServiceLocalizadorMixin).
 */
public final class LocalizadorAssignment {
    private LocalizadorAssignment() {
    }

    public static void assign(ServerWorld world, GameWorldComponent game, List<ServerPlayerEntity> players) {
        int count = ((EnhancedGameWorld) game).getLocalizadorCount();
        ScoreboardRoleSelectorComponent selector = ScoreboardRoleSelectorComponent.KEY.get(world.getScoreboard());
        List<UUID> forced = new ArrayList<>(((EnhancedRoleSelector) selector).getForcedLocalizadores());
        ((EnhancedRoleSelector) selector).getForcedLocalizadores().clear();
        int forcedAssigned = 0;
        for (ServerPlayerEntity player : players) {
            if (!forced.contains(player.getUuid())) {
                continue;
            }
            if (!game.isRole(player, WatheRoles.CIVILIAN)) {
                continue;
            }
            game.addRole(player, LocalizadorRole.LOCALIZADOR);
            giveTrainMap(player);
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
            ServerPlayerEntity localizador = candidates.get(i);
            game.addRole(localizador, LocalizadorRole.LOCALIZADOR);
            giveTrainMap(localizador);
        }
    }

    private static void giveTrainMap(ServerPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(TrainMapItem.ITEM)) {
                TrainMapTextureService.sendTo(player);
                return;
            }
        }
        player.getInventory().insertStack(new ItemStack(TrainMapItem.ITEM));
        TrainMapTextureService.sendTo(player);
    }
}
