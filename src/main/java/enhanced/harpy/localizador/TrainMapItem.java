package enhanced.harpy.localizador;

import enhanced.harpy.client.TrainMapClientHooks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * The Localizador's train map. Using it opens the map screen on the client;
 * the screen only shows dots (never names) fed by the server payload.
 */
public class TrainMapItem extends Item {
    public static final TrainMapItem ITEM = new TrainMapItem();

    public TrainMapItem() {
        super(new Item.Settings().maxCount(1));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            TrainMapClientHooks.toggleRaised.run();
        }
        return TypedActionResult.pass(user.getStackInHand(hand));
    }

    public static ItemStack stack() {
        return new ItemStack(ITEM);
    }
}
