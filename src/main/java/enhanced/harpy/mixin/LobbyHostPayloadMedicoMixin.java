package enhanced.harpy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.doctor4t.wathe.network.LobbyHostPayload;
import enhanced.harpy.medico.MedicoPayloadCount;
import net.minecraft.network.PacketByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Appends the Medico count after Harpy's own settings and at the very end of
 * the lobby-host payload, so the Settings record stays untouched.
 */
@Mixin(LobbyHostPayload.class)
public abstract class LobbyHostPayloadMedicoMixin implements MedicoPayloadCount {
    @Unique
    private int harpyEnhanced$medicoCount;

    @Override
    public int getMedicoCount() {
        return this.harpyEnhanced$medicoCount;
    }

    @Override
    public void setMedicoCount(int medicoCount) {
        this.harpyEnhanced$medicoCount = medicoCount;
    }

    @Unique
    private int harpyEnhanced$alertadorCount;

    @Override
    public int getAlertadorCount() {
        return this.harpyEnhanced$alertadorCount;
    }

    @Override
    public void setAlertadorCount(int alertadorCount) {
        this.harpyEnhanced$alertadorCount = alertadorCount;
    }

    @Unique
    private int harpyEnhanced$ingenieroCount;

    @Override
    public int getIngenieroCount() {
        return this.harpyEnhanced$ingenieroCount;
    }

    @Override
    public void setIngenieroCount(int ingenieroCount) {
        this.harpyEnhanced$ingenieroCount = ingenieroCount;
    }

    @Unique
    private int harpyEnhanced$localizadorCount;

    @Override
    public int getLocalizadorCount() {
        return this.harpyEnhanced$localizadorCount;
    }

    @Override
    public void setLocalizadorCount(int localizadorCount) {
        this.harpyEnhanced$localizadorCount = localizadorCount;
    }

    @Inject(method = "write", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$writeMedicoCount(PacketByteBuf buffer, CallbackInfo ci) {
        buffer.writeInt(this.harpyEnhanced$medicoCount);
        buffer.writeInt(this.harpyEnhanced$alertadorCount);
        buffer.writeInt(this.harpyEnhanced$ingenieroCount);
        buffer.writeInt(this.harpyEnhanced$localizadorCount);
    }

    @ModifyReturnValue(method = "read", at = @At("RETURN"), remap = false)
    private static LobbyHostPayload harpyEnhanced$readMedicoCount(LobbyHostPayload original, PacketByteBuf buffer) {
        int medicoCount = buffer.readableBytes() >= 4 ? buffer.readInt() : 0;
        ((MedicoPayloadCount) (Object) original).setMedicoCount(medicoCount);
        int alertadorCount = buffer.readableBytes() >= 4 ? buffer.readInt() : 0;
        ((MedicoPayloadCount) (Object) original).setAlertadorCount(alertadorCount);
        int ingenieroCount = buffer.readableBytes() >= 4 ? buffer.readInt() : 0;
        ((MedicoPayloadCount) (Object) original).setIngenieroCount(ingenieroCount);
        int localizadorCount = buffer.readableBytes() >= 4 ? buffer.readInt() : 0;
        ((MedicoPayloadCount) (Object) original).setLocalizadorCount(localizadorCount);
        return original;
    }
}
