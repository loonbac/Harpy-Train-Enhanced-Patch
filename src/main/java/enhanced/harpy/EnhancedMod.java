package enhanced.harpy;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import enhanced.harpy.alertador.AlertadorRole;
import enhanced.harpy.ingeniero.IngenieroRole;
import enhanced.harpy.localizador.LocalizadorRole;
import enhanced.harpy.localizador.TrainCarBoundaries;
import enhanced.harpy.localizador.TrainMapItem;
import enhanced.harpy.medico.MedicoRole;
import enhanced.harpy.network.TrainMapPositionsPayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

public class EnhancedMod implements ModInitializer {
    @Override
    public void onInitialize() {
        // Referencing the class runs its static initializer, which registers
        // the Medico role and its announcement text with Wathe.
        MedicoRole.touch();
        // Same for the Alertador role and its announcement text.
        AlertadorRole.touch();
        // Same for the Ingeniero role and its announcement text.
        IngenieroRole.touch();
        // Same for the Localizador role and its announcement text.
        LocalizadorRole.touch();

        Registry.register(Registries.ITEM,
                Identifier.of("harpy_train_enhanced", "train_map"), TrainMapItem.ITEM);

        PayloadTypeRegistry.playS2C().register(TrainMapPositionsPayload.ID, TrainMapPositionsPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 2 != 0) {
                return;
            }
            for (ServerPlayerEntity viewer : server.getPlayerManager().getPlayerList()) {
                GameWorldComponent game = GameWorldComponent.KEY.get(viewer.getServerWorld());
                if (game == null || !game.isRole(viewer, LocalizadorRole.LOCALIZADOR)
                        || !GameFunctions.isPlayerAliveAndSurvival(viewer)) {
                    continue;
                }
                List<TrainMapPositionsPayload.Dot> dots = new ArrayList<>();
                for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
                    if (!GameFunctions.isPlayerAliveAndSurvival(other)) {
                        continue;
                    }
                    dots.add(new TrainMapPositionsPayload.Dot(
                            other.getUuid(), (float) other.getX(), (float) other.getZ(), other == viewer));
                }
                Box playArea = MapVariablesWorldComponent.KEY.get(viewer.getServerWorld()).getPlayArea();
                List<Integer> carBoundaries = TrainCarBoundaries.boundaries(viewer.getServerWorld(), playArea);
                ServerPlayNetworking.send(viewer, new TrainMapPositionsPayload(dots, carBoundaries));
            }
        });
    }
}
