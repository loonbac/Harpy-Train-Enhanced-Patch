package enhanced.harpy.client;

import enhanced.harpy.client.screen.TrainMapScreen;
import enhanced.harpy.network.TrainMapPositionsPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class EnhancedClientMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TrainMapClientHooks.openScreen = () -> {
            var client = net.minecraft.client.MinecraftClient.getInstance();
            client.execute(() -> client.setScreen(new TrainMapScreen()));
        };
        ClientPlayNetworking.registerGlobalReceiver(TrainMapPositionsPayload.ID, (payload, context) -> {
            context.client().execute(() -> TrainMapClientState.set(payload.dots(), payload.carBoundaries()));
        });
    }
}
