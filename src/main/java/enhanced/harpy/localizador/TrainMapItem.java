package enhanced.harpy.localizador;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * The Localizador's train map. Held in the main hand it renders as a
 * first-person tablet (see HeldTrainMap); holding right-click raises it
 * into consult pose. Consuming the use keeps isUsingItem() true while held.
 */
public class TrainMapItem extends Item {
    public static final TrainMapItem ITEM = new TrainMapItem();

    public TrainMapItem() {
        super(new Item.Settings().maxCount(1));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            return TypedActionResult.consume(user.getStackInHand(hand));
        }
        return TypedActionResult.pass(user.getStackInHand(hand));
    }

    public static ItemStack stack() {
        return new ItemStack(ITEM);
    }
}
