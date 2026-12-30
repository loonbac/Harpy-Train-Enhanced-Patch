package enhanced.harpy.medico;

import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.index.HarpyItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * Assigns the configured number of Medicos among the players who are still
 * plain passengers (after killers and vigilantes were picked) and hands each
 * Medico the vitals tablet. Nobody else can ever hold one: it is not sold
 * while a Medico exists (see HarpyPlayerShopMedicoMixin).
 */
public final class MedicoAssignment {
    private MedicoAssignment() {
    }

    public static void assign(ServerWorld world, GameWorldComponent game, List<ServerPlayerEntity> players) {
        int count = ((EnhancedGameWorld) game).getMedicoCount();
        if (count <= 0) {
            return;
        }
        List<ServerPlayerEntity> candidates = new ArrayList<>();
        for (ServerPlayerEntity player : players) {
            if (game.isRole(player, WatheRoles.CIVILIAN)) {
                candidates.add(player);
            }
        }
        Collections.shuffle(candidates, new Random(world.getRandom().nextLong()));
        int amount = Math.min(count, candidates.size());
        for (int i = 0; i < amount; i++) {
            ServerPlayerEntity medico = candidates.get(i);
            game.addRole(medico, MedicoRole.MEDICO);
            medico.getInventory().insertStack(new ItemStack(HarpyItems.VITALS_TABLET));
        }
    }
}
