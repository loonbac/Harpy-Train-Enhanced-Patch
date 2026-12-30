package enhanced.harpy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.gui.screen.ingame.LobbyScreen;
import dev.doctor4t.wathe.network.LobbyHostPayload;
import enhanced.harpy.medico.EnhancedGameWorld;
import enhanced.harpy.medico.MedicoPayloadCount;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the "Medicos" row right below "Vigilantes" on the host tab:
 * {@code 0 - Apagado} disables the role, any positive count shows
 * {@code N - Activo}. LobbyScreen.HostRow is a private record, so the row is
 * built reflectively from the vigilantes row's own constructor.
 */
@Mixin(LobbyScreen.class)
public abstract class LobbyScreenMedicoMixin {
    private static final String MEDICO_KEY = "screen.wathe.lobby.host.medicos";
    private static final String VIGILANTE_KEY = "screen.wathe.lobby.host.vigilantes";

    @Shadow
    protected MinecraftClient client;

    @Shadow
    private List<Object> hostRows;

    @Unique
    private int harpyEnhanced$medicoCount;

    @Inject(method = "loadHostDraft", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$loadMedicoCount(CallbackInfo ci) {
        if (this.client != null && this.client.world != null) {
            GameWorldComponent game = GameWorldComponent.KEY.get(this.client.world);
            this.harpyEnhanced$medicoCount = ((EnhancedGameWorld) game).getMedicoCount();
        }
    }

    @Inject(method = "openHost", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$addMedicoRow(CallbackInfo ci) {
        try {
            for (int i = 0; i < this.hostRows.size(); i++) {
                Object row = this.hostRows.get(i);
                if (VIGILANTE_KEY.equals(labelKey(row))) {
                    this.hostRows.add(i + 1, medicoRow(row));
                    return;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to add the Medicos row to the lobby screen", e);
        }
    }

    @ModifyReturnValue(method = "tabOf", at = @At("RETURN"), remap = false)
    private static int harpyEnhanced$medicoTab(int original, Object row) {
        try {
            if (MEDICO_KEY.equals(labelKey(row))) {
                return 0;
            }
        } catch (ReflectiveOperationException ignored) {
            // fall through to Harpy's own tab choice
        }
        return original;
    }

    @ModifyReturnValue(method = "hostPayload", at = @At("RETURN"), remap = false)
    private LobbyHostPayload harpyEnhanced$attachMedicoCount(LobbyHostPayload original) {
        ((MedicoPayloadCount) (Object) original).setMedicoCount(this.harpyEnhanced$medicoCount);
        return original;
    }

    @Unique
    private static String labelKey(Object row) throws ReflectiveOperationException {
        Method accessor = row.getClass().getMethod("labelKey");
        return (String) accessor.invoke(row);
    }

    @Unique
    private Object medicoRow(Object template) throws ReflectiveOperationException {
        Constructor<?> constructor = template.getClass().getDeclaredConstructor(
                String.class, Supplier.class, IntConsumer.class, String.class, Runnable.class, Supplier.class);
        constructor.setAccessible(true);
        Supplier<Text> value = () -> this.harpyEnhanced$medicoCount == 0
                ? Text.translatable("screen.wathe.lobby.host.medico.off")
                : Text.translatable("screen.wathe.lobby.host.medico.on", this.harpyEnhanced$medicoCount);
        IntConsumer cycle = step -> {
            int next = this.harpyEnhanced$medicoCount + step;
            if (next > 7) {
                next = 0;
            }
            if (next < 0) {
                next = 7;
            }
            this.harpyEnhanced$medicoCount = next;
        };
        return constructor.newInstance(MEDICO_KEY, value, cycle, null, null, null);
    }
}
