package enhanced.harpy.mixin;

import dev.doctor4t.wathe.cca.ScoreboardRoleSelectorComponent;
import enhanced.harpy.medico.EnhancedRoleSelector;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the forced-Medico list to Wathe's ScoreboardRoleSelectorComponent,
 * mirroring Harpy's forcedShapeshifters list. Persisted as a list of
 * {uuid} compounds next to Wathe's killerRounds/vigilanteRounds.
 */
@Mixin(ScoreboardRoleSelectorComponent.class)
public abstract class ScoreboardRoleSelectorMedicoMixin implements EnhancedRoleSelector {
    @Unique
    private final List<UUID> harpyEnhanced$forcedMedicos = new ArrayList<>();

    @Override
    public List<UUID> getForcedMedicos() {
        return this.harpyEnhanced$forcedMedicos;
    }

    @Unique
    private final List<UUID> harpyEnhanced$forcedAlertadores = new ArrayList<>();

    @Override
    public List<UUID> getForcedAlertadores() {
        return this.harpyEnhanced$forcedAlertadores;
    }

    @Unique
    private final List<UUID> harpyEnhanced$forcedIngenieros = new ArrayList<>();

    @Override
    public List<UUID> getForcedIngenieros() {
        return this.harpyEnhanced$forcedIngenieros;
    }

    @Unique
    private final List<UUID> harpyEnhanced$forcedLocalizadores = new ArrayList<>();

    @Override
    public List<UUID> getForcedLocalizadores() {
        return this.harpyEnhanced$forcedLocalizadores;
    }

    @Inject(method = "writeToNbt", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$writeForcedMedicos(NbtCompound tag, RegistryWrapper.WrapperLookup registryLookup, CallbackInfo ci) {
        NbtList forcedMedicos = new NbtList();
        for (UUID uuid : this.harpyEnhanced$forcedMedicos) {
            NbtCompound compound = new NbtCompound();
            compound.putUuid("uuid", uuid);
            forcedMedicos.add(compound);
        }
        tag.put("forcedMedicos", forcedMedicos);
        NbtList forcedAlertadores = new NbtList();
        for (UUID uuid : this.harpyEnhanced$forcedAlertadores) {
            NbtCompound compound = new NbtCompound();
            compound.putUuid("uuid", uuid);
            forcedAlertadores.add(compound);
        }
        tag.put("forcedAlertadores", forcedAlertadores);
        NbtList forcedIngenieros = new NbtList();
        for (UUID uuid : this.harpyEnhanced$forcedIngenieros) {
            NbtCompound compound = new NbtCompound();
            compound.putUuid("uuid", uuid);
            forcedIngenieros.add(compound);
        }
        tag.put("forcedIngenieros", forcedIngenieros);
        NbtList forcedLocalizadores = new NbtList();
        for (UUID uuid : this.harpyEnhanced$forcedLocalizadores) {
            NbtCompound compound = new NbtCompound();
            compound.putUuid("uuid", uuid);
            forcedLocalizadores.add(compound);
        }
        tag.put("forcedLocalizadores", forcedLocalizadores);
    }

    @Inject(method = "readFromNbt", at = @At("TAIL"), remap = false)
    private void harpyEnhanced$readForcedMedicos(NbtCompound tag, RegistryWrapper.WrapperLookup registryLookup, CallbackInfo ci) {
        this.harpyEnhanced$forcedMedicos.clear();
        for (NbtElement element : tag.getList("forcedMedicos", NbtElement.COMPOUND_TYPE)) {
            NbtCompound compound = (NbtCompound) element;
            if (compound.containsUuid("uuid")) {
                this.harpyEnhanced$forcedMedicos.add(compound.getUuid("uuid"));
            }
        }
        this.harpyEnhanced$forcedAlertadores.clear();
        for (NbtElement element : tag.getList("forcedAlertadores", NbtElement.COMPOUND_TYPE)) {
            NbtCompound compound = (NbtCompound) element;
            if (compound.containsUuid("uuid")) {
                this.harpyEnhanced$forcedAlertadores.add(compound.getUuid("uuid"));
            }
        }
        this.harpyEnhanced$forcedIngenieros.clear();
        for (NbtElement element : tag.getList("forcedIngenieros", NbtElement.COMPOUND_TYPE)) {
            NbtCompound compound = (NbtCompound) element;
            if (compound.containsUuid("uuid")) {
                this.harpyEnhanced$forcedIngenieros.add(compound.getUuid("uuid"));
            }
        }
        this.harpyEnhanced$forcedLocalizadores.clear();
        for (NbtElement element : tag.getList("forcedLocalizadores", NbtElement.COMPOUND_TYPE)) {
            NbtCompound compound = (NbtCompound) element;
            if (compound.containsUuid("uuid")) {
                this.harpyEnhanced$forcedLocalizadores.add(compound.getUuid("uuid"));
            }
        }
    }
}
