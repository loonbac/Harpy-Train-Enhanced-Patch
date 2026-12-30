package enhanced.harpy.mixin;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import enhanced.harpy.medico.EnhancedGameWorld;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameWorldComponent.class)
public abstract class GameWorldComponentMedicoMixin implements EnhancedGameWorld {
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

    // Persisted (and synced to clients) next to Harpy's own counts.
    @Inject(method = "writeToNbt", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$writeMedicoCount(NbtCompound nbt, RegistryWrapper.WrapperLookup registries, CallbackInfo ci) {
        nbt.putInt("harpyEnhancedMedicoCount", this.harpyEnhanced$medicoCount);
        nbt.putInt("harpyEnhancedAlertadorCount", this.harpyEnhanced$alertadorCount);
        nbt.putInt("harpyEnhancedIngenieroCount", this.harpyEnhanced$ingenieroCount);
        nbt.putInt("harpyEnhancedLocalizadorCount", this.harpyEnhanced$localizadorCount);
    }

    @Inject(method = "readFromNbt", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$readMedicoCount(NbtCompound nbt, RegistryWrapper.WrapperLookup registries, CallbackInfo ci) {
        this.harpyEnhanced$medicoCount = nbt.getInt("harpyEnhancedMedicoCount");
        this.harpyEnhanced$alertadorCount = nbt.getInt("harpyEnhancedAlertadorCount");
        this.harpyEnhanced$ingenieroCount = nbt.getInt("harpyEnhancedIngenieroCount");
        this.harpyEnhanced$localizadorCount = nbt.getInt("harpyEnhancedLocalizadorCount");
    }
}
