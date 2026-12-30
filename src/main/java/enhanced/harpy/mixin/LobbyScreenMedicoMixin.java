package enhanced.harpy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.gui.screen.ingame.LobbyScreen;
import dev.doctor4t.wathe.network.LobbyHostPayload;
import enhanced.harpy.medico.EnhancedGameWorld;
import enhanced.harpy.medico.MedicoPayloadCount;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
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

    @Shadow @Mutable
    private static Map<String, Integer> HOST_TAB_OF;

    @Unique
    private int harpyEnhanced$medicoCount;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void harpyEnhanced$registerMedicoTab(CallbackInfo ci) {
        Map<String, Integer> tabs = new HashMap<>(HOST_TAB_OF);
        tabs.put(MEDICO_KEY, 0);
        HOST_TAB_OF = Collections.unmodifiableMap(tabs);
    }

    @Inject(method = "loadHostDraft", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$loadMedicoCount(CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.world != null) {
            GameWorldComponent game = GameWorldComponent.KEY.get(mc.world);
            this.harpyEnhanced$medicoCount = ((EnhancedGameWorld) game).getMedicoCount();
        }
    }

    @Inject(method = "openHost", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$addMedicoRow(CallbackInfo ci) {
        try {
            List<Object> rows = harpyEnhanced$hostRows();
            for (int i = 0; i < rows.size(); i++) {
                Object row = rows.get(i);
                if (VIGILANTE_KEY.equals(labelKey(row))) {
                    rows.add(i + 1, medicoRow(row));
                    return;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to add the Medicos row to the lobby screen", e);
        }
    }

    @Unique
    @SuppressWarnings("unchecked")
    private List<Object> harpyEnhanced$hostRows() {
        try {
            java.lang.reflect.Field field = LobbyScreen.class.getDeclaredField("hostRows");
            field.setAccessible(true);
            return (List<Object>) field.get(this);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to access LobbyScreen.hostRows", e);
        }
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
