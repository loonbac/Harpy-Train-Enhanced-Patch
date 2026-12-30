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
 * Adds the "Alertadores" row right below "Medicos" on the host tab:
 * {@code 0 - Apagado} disables the role, any positive count shows
 * {@code N - Activo}. Mirrors LobbyScreenMedicoMixin.
 */
@Mixin(LobbyScreen.class)
public abstract class LobbyScreenAlertadorMixin {
    private static final String ALERTADOR_KEY = "screen.wathe.lobby.host.alertadores";
    private static final String MEDICO_KEY = "screen.wathe.lobby.host.medicos";

    @Shadow @Mutable
    private static Map<String, Integer> HOST_TAB_OF;

    @Unique
    private int harpyEnhanced$alertadorCount;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void harpyEnhanced$registerAlertadorTab(CallbackInfo ci) {
        Map<String, Integer> tabs = new HashMap<>(HOST_TAB_OF);
        tabs.put(ALERTADOR_KEY, 0);
        HOST_TAB_OF = Collections.unmodifiableMap(tabs);
    }

    @Inject(method = "loadHostDraft", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$loadAlertadorCount(CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.world != null) {
            GameWorldComponent game = GameWorldComponent.KEY.get(mc.world);
            this.harpyEnhanced$alertadorCount = ((EnhancedGameWorld) game).getAlertadorCount();
        }
    }

    @Inject(method = "openHost", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$addAlertadorRow(CallbackInfo ci) {
        try {
            List<Object> rows = harpyEnhanced$hostRows();
            for (int i = 0; i < rows.size(); i++) {
                Object row = rows.get(i);
                if (MEDICO_KEY.equals(labelKey(row))) {
                    rows.add(i + 1, alertadorRow(row));
                    return;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to add the Alertadores row to the lobby screen", e);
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
    private LobbyHostPayload harpyEnhanced$attachAlertadorCount(LobbyHostPayload original) {
        ((MedicoPayloadCount) (Object) original).setAlertadorCount(this.harpyEnhanced$alertadorCount);
        return original;
    }

    @Unique
    private static String labelKey(Object row) throws ReflectiveOperationException {
        Method accessor = row.getClass().getMethod("labelKey");
        return (String) accessor.invoke(row);
    }

    @Unique
    private Object alertadorRow(Object template) throws ReflectiveOperationException {
        Constructor<?> constructor = template.getClass().getDeclaredConstructor(
                String.class, Supplier.class, IntConsumer.class, String.class, Runnable.class, Supplier.class);
        constructor.setAccessible(true);
        Supplier<Text> value = () -> this.harpyEnhanced$alertadorCount == 0
                ? Text.translatable("screen.wathe.lobby.host.alertador.off")
                : Text.translatable("screen.wathe.lobby.host.alertador.on", this.harpyEnhanced$alertadorCount);
        IntConsumer cycle = step -> {
            int next = this.harpyEnhanced$alertadorCount + step;
            if (next > 7) {
                next = 0;
            }
            if (next < 0) {
                next = 7;
            }
            this.harpyEnhanced$alertadorCount = next;
        };
        return constructor.newInstance(ALERTADOR_KEY, value, cycle, null, null, null);
    }
}
