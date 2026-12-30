package enhanced.harpy.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.doctor4t.wathe.cca.HarpyPlayerShop;
import dev.doctor4t.wathe.index.HarpyItems;
import dev.doctor4t.wathe.util.ShopEntry;
import enhanced.harpy.medico.MedicoShop;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * While a Medico is in the round, the vitals tablet leaves the shop list
 * entirely (menu and server-side buy list share this method), so nobody can
 * buy it. The shared Harpy list is copied, never mutated.
 */
@Mixin(HarpyPlayerShop.class)
public interface HarpyPlayerShopMedicoMixin {
    @ModifyReturnValue(method = "entriesFor", at = @At("RETURN"), remap = false)
    private static List<ShopEntry> harpyEnhanced$hideVitalsTablet(List<ShopEntry> original, @NotNull PlayerEntity player) {
        if (!MedicoShop.tabletBlocked(player.getWorld())) {
            return original;
        }
        List<ShopEntry> filtered = new ArrayList<>(original);
        filtered.removeIf(entry -> entry.stack().isOf(HarpyItems.VITALS_TABLET));
        return filtered;
    }
}
