package enhanced.harpy.client;

import enhanced.harpy.client.screen.TrainMapScreen;
import enhanced.harpy.network.TrainMapPositionsPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class EnhancedClientMod implements ClientModInitializer {
    public static boolean tabPeek;
    @Override
    public void onInitializeClient() {
        TrainMapClientHooks.openScreen = () -> {
            var client = net.minecraft.client.MinecraftClient.getInstance();
            client.execute(() -> client.setScreen(new TrainMapScreen()));
        };
        ClientPlayNetworking.registerGlobalReceiver(TrainMapPositionsPayload.ID, (payload, context) -> {
            context.client().execute(() -> TrainMapClientState.set(payload.dots()));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (tabPeek && client.world != null && client.player != null
                    && !InputUtil.isKeyPressed(client.getWindow().getHandle(), GLFW.GLFW_KEY_TAB)) {
                tabPeek = false;
                client.setScreen(new TrainMapScreen());
            }
        });
    }
}
