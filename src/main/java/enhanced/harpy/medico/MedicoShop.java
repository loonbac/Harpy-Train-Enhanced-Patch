package enhanced.harpy.medico;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.world.World;

/**
 * Whether the vitals tablet must stay out of the shop: true for the whole
 * round while at least one Medico is assigned.
 */
public final class MedicoShop {
    private MedicoShop() {
    }

    public static boolean tabletBlocked(World world) {
        if (world == null) {
            return false;
        }
        GameWorldComponent game = GameWorldComponent.KEY.get(world);
        return game != null && !game.getAllWithRole(MedicoRole.MEDICO).isEmpty();
    }
}
