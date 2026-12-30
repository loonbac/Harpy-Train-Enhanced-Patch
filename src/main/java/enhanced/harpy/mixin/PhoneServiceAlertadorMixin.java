package enhanced.harpy.mixin;

import dev.doctor4t.wathe.game.phone.PhoneService;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Static invokers into Harpy's PhoneService so the Alertador death hook can
 * allocate a message id and deliver through the same code path as the phone
 * app (anonymity handling, inbox packet, chat line and sound).
 */
@Mixin(PhoneService.class)
public interface PhoneServiceAlertadorMixin {
    @Invoker(value = "nextMessageId", remap = false)
    static int harpyEnhanced$nextMessageId() {
        throw new AssertionError();
    }

    @Invoker(value = "deliver", remap = false)
    static void harpyEnhanced$deliver(ServerPlayerEntity sender, ServerPlayerEntity target,
                                      int messageId, int kind, String content, boolean voicePending) {
        throw new AssertionError();
    }
}
