package enhanced.harpy.client;

import enhanced.harpy.network.TrainMapPositionsPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class EnhancedClientMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TrainMapClientHooks.toggleRaised = () -> TrainMapClientState.tabletRaised = !TrainMapClientState.tabletRaised;
        ClientPlayNetworking.registerGlobalReceiver(TrainMapPositionsPayload.ID, (payload, context) -> {
            context.client().execute(() -> TrainMapClientState.set(payload.dots()));
        });
    }
}
